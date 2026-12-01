package com.notgae.backend.studyroom.controller;

import com.notgae.backend.studyroom.watch.service.StudyRoomVideoMetadataAttemptLimiter;

import com.notgae.backend.member.domain.*;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.*;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import static com.notgae.backend.support.HttpCsrfTestSupport.withCsrf;
import static org.assertj.core.api.Assertions.*;

@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "spring.jpa.hibernate.ddl-auto=validate","spring.flyway.enabled=true",
    "spring.data.redis.timeout=700ms","spring.data.redis.connect-timeout=700ms",
    "spring.security.oauth2.client.registration.google.client-id=test",
    "spring.security.oauth2.client.registration.google.client-secret=test",
    "spring.security.oauth2.client.registration.naver.client-id=test",
    "spring.security.oauth2.client.registration.naver.client-secret=test"
})
@Import(JoinLimiterRedisMemoryIntegrationTest.Infrastructure.class)
class JoinLimiterRedisMemoryIntegrationTest {
    @Container @ServiceConnection static PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:16-alpine");
    @Container static GenericContainer<?> redisContainer=new GenericContainer<>("redis:7.4-alpine")
        .withExposedPorts(6379).withLabel("study-audit","23-noeviction")
        .withCommand("redis-server","--maxmemory","256mb","--maxmemory-policy","noeviction");
    @Container static GenericContainer<?> legacyRedis=new GenericContainer<>("redis:7.4-alpine")
        .withExposedPorts(6379).withLabel("study-audit","23-lru")
        .withCommand("redis-server","--maxmemory","2mb","--maxmemory-policy","allkeys-lru","--maxmemory-samples","10");
    @DynamicPropertySource static void redisProperties(DynamicPropertyRegistry p){p.add("spring.data.redis.host",redisContainer::getHost);p.add("spring.data.redis.port",()->redisContainer.getMappedPort(6379));}
    @TestConfiguration(proxyBeanMethods=false) static class Infrastructure {
        @Bean StudyRoomPlaylistHttpIntegrationTest.TestSessionController memorySessionController(){return new StudyRoomPlaylistHttpIntegrationTest.TestSessionController();}
        @Bean @org.springframework.core.annotation.Order(0) org.springframework.security.web.SecurityFilterChain memoryTestSessionEndpoints(org.springframework.security.config.annotation.web.builders.HttpSecurity http) throws Exception {
            return http.securityMatcher("/__test/**").csrf(csrf -> csrf.disable()).authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build();
        }
    }
    @Autowired MemberRepository members;
    @Autowired StudyRoomService rooms;
    @Autowired RoomJoinAttemptLimiter limiter;
    @Autowired StudyRoomVideoMetadataAttemptLimiter metadataLimiter;
    @Autowired StudyRoomOwnerConnectionRegistry registry;
    @Autowired StringRedisTemplate redis;
    @Autowired JdbcTemplate jdbc;
    @Autowired org.springframework.cache.CacheManager cacheManager;
    @LocalServerPort int port;
    final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    final List<String> fillKeys=new ArrayList<>();
    static final List<String> ownerConnections=new ArrayList<>();
    static final String RIGHT="fixture-room-key",WRONG="fixture-wrong-key";
    static UUID expiryMember;static Long expiryRoom;static String expiryCookie;static long expiryStarted;
    UUID guest;Long room;String cookie;
    String key(Long r,UUID m){return "studyroom:join:attempt:"+r+":"+m;}
    UUID member(){String suffix=UUID.randomUUID().toString();return members.saveAndFlush(Member.createOAuthMember(suffix+"@example.test","fixture",null,OAuthProvider.GOOGLE,suffix)).getId();}
    Long createRoom(){UUID owner=member();String connection=UUID.randomUUID().toString();registry.connected(connection,owner);ownerConnections.add(connection);return rooms.create(owner,new StudyRoomCreateRequest("audit23","isolated Redis",20,StudyRoomVisibility.PRIVATE,RIGHT)).id();}
    @BeforeEach void setup()throws Exception {guest=member();room=createRoom();cookie=login(guest);}
    @AfterEach void cleanup(){config(redis,"maxmemory","256mb");if(!fillKeys.isEmpty())redis.delete(fillKeys);}
    void config(StringRedisTemplate template,String property,String value){try(var c=template.getConnectionFactory().getConnection()){c.serverCommands().setConfig(property,value);}}
    String setting(StringRedisTemplate template,String property){try(var c=template.getConnectionFactory().getConnection()){return c.serverCommands().getConfig(property).getProperty(property);}}
    long info(StringRedisTemplate template,String section,String property){try(var c=template.getConnectionFactory().getConnection()){return Long.parseLong(c.serverCommands().info(section).getProperty(property));}}
    long oomErrors(){try(var c=redis.getConnectionFactory().getConnection()){return Long.parseLong(c.serverCommands().info("errorstats").getProperty("errorstat_OOM","count=0").substring(6));}}
    void awaitCached(String key)throws InterruptedException {long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);while(!Boolean.TRUE.equals(redis.hasKey(key))&&System.nanoTime()<deadline)Thread.sleep(20);assertThat(redis.hasKey(key)).isTrue();}
    HttpResponse<String> request(String method,String path,String session,String body)throws Exception {
        var b=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).timeout(Duration.ofSeconds(20));
        if(session!=null)b.header("Cookie",session);if(body!=null)b.header("Content-Type","application/json");
        b.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body));
        return http.send(withCsrf(b.build()),HttpResponse.BodyHandlers.ofString());
    }
    String login(UUID m)throws Exception {var r=request("POST","/__test/session/"+m,null,null);assertThat(r.statusCode()).isEqualTo(204);return r.headers().allValues("set-cookie").stream().map(v->v.split(";",2)[0]).filter(v->v.startsWith("JSESSIONID=")).findFirst().orElseThrow();}
    int join(Long target,String session,String password)throws Exception {return request("POST","/api/study-rooms/"+target+"/join",session,"{\"password\":\""+password+"\"}").statusCode();}
    int join(String password)throws Exception{return join(room,cookie,password);}
    int detail(Long target)throws Exception{return request("GET","/api/study-rooms/"+target,cookie,null).statusCode();}
    void notJoined(){assertThat(jdbc.queryForObject("select count(*) from study_room_members where member_id=?",Long.class,guest)).isZero();}

    @Test @Order(1) void composePolicyAndStartNaturalSixHundredSecondWindow()throws Exception {
        assertThat(setting(redis,"maxmemory-policy")).isEqualTo("noeviction");assertThat(setting(redis,"maxmemory")).isEqualTo("268435456");
        expiryMember=guest;expiryRoom=room;expiryCookie=cookie;expiryStarted=System.nanoTime();
        for(int i=0;i<5;i++)assertThat(join(WRONG)).isEqualTo(403);
        long ttl=redis.getExpire(key(room,guest),TimeUnit.MILLISECONDS);assertThat(ttl).isBetween(590000L,600000L);
        assertThat(join(RIGHT)).isEqualTo(429);notJoined();assertThat(redis.opsForValue().get(key(room,guest))).isEqualTo("6");
        System.out.printf("AUDIT23 policy=%s maxmemory=%s initialTTL=%d version=%s%n",setting(redis,"maxmemory-policy"),setting(redis,"maxmemory"),ttl,redisContainer.execInContainer("redis-server","--version").getStdout());
    }
    @Test @Order(2) void legacyAllkeysLruCanEvictLiveLimiterAndResetAttempts()throws Exception {
        var factory=new LettuceConnectionFactory(legacyRedis.getHost(),legacyRedis.getMappedPort(6379));factory.afterPropertiesSet();factory.start();
        try {
            var legacy=new StringRedisTemplate(factory);var productionLimiter=new RoomJoinAttemptLimiter(legacy);UUID id=UUID.randomUUID();String target=key(99L,id);
            assertThat(setting(legacy,"maxmemory-policy")).isEqualTo("allkeys-lru");
            for(int i=0;i<5;i++)productionLimiter.acquire(id,99L);
            assertThatThrownBy(()->productionLimiter.acquire(id,99L)).isInstanceOfSatisfying(ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(429));
            long ttl=legacy.getExpire(target,TimeUnit.MILLISECONDS);assertThat(ttl).isGreaterThan(590000);
            Thread.sleep(1500);String payload="x".repeat(32768);
            for(int i=0;i<256;i++)legacy.opsForValue().set("studyRoomDetail::pressure:"+i,payload);
            long evicted=info(legacy,"stats","evicted_keys");assertThat(evicted).isGreaterThan(0);
            assertThat(legacy.hasKey(target)).as("LRU eviction must actually be observed, never simulated by deleting the limiter key").isFalse();
            config(legacy,"maxmemory","64mb");productionLimiter.acquire(id,99L);assertThat(legacy.opsForValue().get(target)).isEqualTo("1");
            System.out.printf("AUDIT23 legacy remainingTTLBeforePressure=%d evicted=%d resetCount=1 (real limiter component, not HTTP)%n",ttl,evicted);
        }finally{factory.destroy();}
    }
    @Test @Order(3) void noevictionOomPreservesAttemptsAndFailsClosedWhileCacheMissFails()throws Exception {
        for(int i=0;i<5;i++)assertThat(join(WRONG)).isEqualTo(403);
        String target=key(room,guest);long ttlBefore=redis.getExpire(target,TimeUnit.MILLISECONDS);
        assertThat(cacheManager).isInstanceOf(org.springframework.data.redis.cache.RedisCacheManager.class);
        assertThat(detail(room)).isEqualTo(200);awaitCached("studyRoomDetail::"+room);assertThat(redis.hasKey("studyRoomDetail::"+room)).isTrue();
        Long coldRoom=createRoom();cacheManager.getCache("studyRoomDetail").evict(coldRoom);
        assertThat(redis.hasKey("studyRoomDetail::"+coldRoom)).isFalse();
        UUID freshMember=member();String freshCookie=login(freshMember);
        long beforeEvictions=info(redis,"stats","evicted_keys");long baseline=info(redis,"memory","used_memory");
        config(redis,"maxmemory",Long.toString(baseline+512*1024));
        DataAccessException oom=null;String payload="x".repeat(32768);
        for(int i=0;i<256;i++){String fill="studyRoomDetail::audit23-pressure:"+i;fillKeys.add(fill);try{redis.opsForValue().set(fill,payload);}catch(DataAccessException ex){oom=ex;break;}}
        assertThat(oom).isNotNull();assertThat(oom.getMostSpecificCause().getMessage()).containsIgnoringCase("OOM");
        // Force an unequivocal over-limit condition; failed large SET may otherwise leave small headroom.
        config(redis,"maxmemory",Long.toString(baseline/2));
        assertThat(redis.opsForValue().get(target)).isEqualTo("5");
        long ttlDuring=redis.getExpire(target,TimeUnit.MILLISECONDS);assertThat(ttlDuring).isPositive().isLessThanOrEqualTo(ttlBefore);
        int denied=join(RIGHT);assertThat(denied).isEqualTo(500);notJoined();assertThat(redis.opsForValue().get(target)).isEqualTo("5");
        assertThat(join(room,freshCookie,RIGHT)).isEqualTo(500);
        assertThat(jdbc.queryForObject("select count(*) from study_room_members where member_id=?",Long.class,freshMember)).isZero();
        long forcedLimit=Long.parseLong(setting(redis,"maxmemory"));
        assertThat(info(redis,"memory","used_memory")).isGreaterThan(forcedLimit);
        int cached=detail(room);assertThat(cached).isEqualTo(200);
        assertThat(info(redis,"memory","used_memory")).isGreaterThan(forcedLimit);
        assertThat(redis.hasKey("studyRoomDetail::"+coldRoom)).isFalse();
        long oomBeforeCache=oomErrors();
        int miss=detail(coldRoom);assertThat(miss).isEqualTo(200);
        // The configured cache writer is asynchronous: HTTP can succeed while its SET fails.
        long cacheDeadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while(oomErrors()<=oomBeforeCache&&System.nanoTime()<cacheDeadline)Thread.sleep(20);
        long oomAfterCache=oomErrors();assertThat(oomAfterCache).isGreaterThan(oomBeforeCache);
        assertThat(redis.hasKey("studyRoomDetail::"+coldRoom)).isFalse();
        assertThat(redis.opsForValue().get(target)).isEqualTo("5");
        System.out.printf("AUDIT23 actualColdStatus=%d keyAfter=false cacheOOM=%d->%d used=%d cap=%d%n",miss,oomBeforeCache,oomAfterCache,info(redis,"memory","used_memory"),forcedLimit);
        System.out.printf("AUDIT23 pressure baseline=%d initialCap=%d forcedCap=%d used=%d%n",baseline,baseline+512*1024,forcedLimit,info(redis,"memory","used_memory"));
        assertThat(request("GET","/api/study-rooms",cookie,null).statusCode()).isEqualTo(200);
        assertThatThrownBy(()->metadataLimiter.acquire(UUID.randomUUID())).isInstanceOfSatisfying(ResponseStatusException.class,e->assertThat(e.getStatusCode().value()).isEqualTo(503));
        assertThat(info(redis,"stats","evicted_keys")).isEqualTo(beforeEvictions);
        config(redis,"maxmemory","256mb");redis.delete(fillKeys);fillKeys.clear();
        assertThat(redis.opsForValue().get(target)).isEqualTo("5");assertThat(join(RIGHT)).isEqualTo(429);notJoined();assertThat(detail(coldRoom)).isEqualTo(200);awaitCached("studyRoomDetail::"+coldRoom);
        long ttlRecovered=redis.getExpire(target,TimeUnit.MILLISECONDS);
        assertThat(ttlRecovered).isPositive().isLessThanOrEqualTo(ttlDuring);
        assertThat(redis.opsForValue().get(target)).isEqualTo("6");
        System.out.printf("AUDIT23 recoveredTTL=%d count=6 cacheRestored=true%n",ttlRecovered);
        System.out.printf("AUDIT23 noeviction OOM=%s joinHTTP=%d cachedGET=%d cacheMissGET=%d listGET=200 TTL=%d->%d count=5 preserved recoveryJoin=429 metadataLimiter=503%n",oom.getMostSpecificCause().getMessage(),denied,cached,miss,ttlBefore,ttlDuring);
    }
    @Test @Order(4) void concurrentRequestsAndKeyIsolation()throws Exception {
        try(var pool=Executors.newFixedThreadPool(12)){
            var start=new CountDownLatch(1);List<Future<Integer>> futures=new ArrayList<>();
            for(int i=0;i<12;i++)futures.add(pool.submit(()->{start.await();return join(WRONG);}));start.countDown();
            List<Integer> codes=new ArrayList<>();for(var f:futures)codes.add(f.get(40,TimeUnit.SECONDS));
            assertThat(codes.stream().filter(c->c==403).count()).isEqualTo(5);assertThat(codes.stream().filter(c->c==429).count()).isEqualTo(7);notJoined();
        }
        assertThat(redis.opsForValue().get(key(room,guest))).isEqualTo("12");long before=redis.getExpire(key(room,guest),TimeUnit.MILLISECONDS);
        Thread.sleep(1100);assertThat(join(RIGHT)).isEqualTo(429);assertThat(redis.getExpire(key(room,guest),TimeUnit.MILLISECONDS)).isLessThan(before-900);
        UUID other=member();assertThat(join(room,login(other),WRONG)).isEqualTo(403);Long otherRoom=createRoom();assertThat(join(otherRoom,cookie,WRONG)).isEqualTo(403);
        assertThat(redis.opsForValue().get(key(room,other))).isEqualTo("1");assertThat(redis.opsForValue().get(key(otherRoom,guest))).isEqualTo("1");
        System.out.println("AUDIT23 parallelHTTP=12 passwordChecks=5 status403=5 status429=7; member/room independent; TTL non-sliding");
    }
    @Test @Order(5) void redisUnavailableBlocksJoinAndCacheReadsButListRemainsAvailable()throws Exception {
        for(int i=0;i<5;i++)assertThat(join(WRONG)).isEqualTo(403);assertThat(detail(room)).isEqualTo(200);
        redisContainer.getDockerClient().pauseContainerCmd(redisContainer.getContainerId()).exec();
        try {assertThat(join(RIGHT)).isEqualTo(500);notJoined();assertThat(detail(room)).isEqualTo(500);assertThat(request("GET","/api/study-rooms",cookie,null).statusCode()).isEqualTo(200);}
        finally{redisContainer.getDockerClient().unpauseContainerCmd(redisContainer.getContainerId()).exec();}
        assertThat(join(RIGHT)).isEqualTo(429);notJoined();assertThat(redis.getExpire(key(room,guest),TimeUnit.MILLISECONDS)).isPositive();assertThat(detail(room)).isEqualTo(200);
        System.out.println("AUDIT23 Redis unavailable join=500 cacheHitRead=500 list=200 recoveryJoin=429 cacheRead=200");
    }
    @Test @Order(99) @Timeout(660) void naturalExpiryAllowsFreshAttemptWithoutChangingTtl()throws Exception {
        String target=key(expiryRoom,expiryMember);long remaining=redis.getExpire(target,TimeUnit.MILLISECONDS);assertThat(remaining).isPositive();
        long deadline=expiryStarted+TimeUnit.SECONDS.toNanos(630);
        while(Boolean.TRUE.equals(redis.hasKey(target))&&System.nanoTime()<deadline)Thread.sleep(500);
        assertThat(redis.hasKey(target)).isFalse();assertThat(join(expiryRoom,expiryCookie,WRONG)).isEqualTo(403);assertThat(redis.opsForValue().get(target)).isEqualTo("1");
        assertThat(jdbc.queryForObject("select count(*) from study_room_members where member_id=?",Long.class,expiryMember)).isZero();
        System.out.printf("AUDIT23 natural600s expiry elapsed=%ds newAttemptHTTP=403 count=1%n",TimeUnit.NANOSECONDS.toSeconds(System.nanoTime()-expiryStarted));
    }
}
