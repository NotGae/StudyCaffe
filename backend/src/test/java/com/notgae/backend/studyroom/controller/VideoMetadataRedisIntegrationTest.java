package com.notgae.backend.studyroom.controller;

import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistService;

import com.notgae.backend.member.domain.*;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.watch.dto.StudyRoomPlaylistDtos.WatchSettingsRequest;
import com.notgae.backend.studyroom.service.*;
import com.notgae.backend.studyroom.watch.youtube.YoutubeVideoMetadataClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static com.notgae.backend.support.HttpCsrfTestSupport.withCsrf;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT, properties={
    "spring.jpa.hibernate.ddl-auto=validate", "spring.flyway.enabled=true",
    "spring.data.redis.timeout=700ms", "spring.data.redis.connect-timeout=700ms",
    "spring.security.oauth2.client.registration.google.client-id=test",
    "spring.security.oauth2.client.registration.google.client-secret=test",
    "spring.security.oauth2.client.registration.naver.client-id=test",
    "spring.security.oauth2.client.registration.naver.client-secret=test"
})
@Import({StudyRoomPlaylistHttpIntegrationTest.TestInfrastructure.class, VideoMetadataRedisIntegrationTest.Infrastructure.class})
class VideoMetadataRedisIntegrationTest {
    @Container @ServiceConnection static PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:16-alpine");
    @Container static GenericContainer<?> redisContainer=new RestartableRedis();
    // Docker reallocates dynamic host ports on stop/start. Keep this test endpoint stable.
    static class RestartableRedis extends GenericContainer<RestartableRedis> {
        RestartableRedis(){super("redis:7.4-alpine");addFixedExposedPort(availablePort(),6379);}
        static int availablePort(){try(var socket=new java.net.ServerSocket(0)){return socket.getLocalPort();}catch(java.io.IOException ex){throw new IllegalStateException(ex);}}
    }
    @DynamicPropertySource static void redisProperties(DynamicPropertyRegistry p) {
        p.add("spring.data.redis.host",redisContainer::getHost);
        p.add("spring.data.redis.port",()->redisContainer.getMappedPort(6379));
    }
    static final AtomicInteger externalCalls=new AtomicInteger();
    static volatile String upstreamBody="{\"items\":[]}";
    static volatile int upstreamStatus=200;
    static volatile CountDownLatch entered,release;
    static final ExecutorService upstreamExecutor=Executors.newCachedThreadPool();
    static final HttpServer upstream=startUpstream();
    static HttpServer startUpstream() {
        try {
            var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            server.setExecutor(upstreamExecutor);
            server.createContext("/youtube/v3/videos",exchange->{
                externalCalls.incrementAndGet();
                var currentEntered=entered;var currentRelease=release;
                if(currentEntered!=null)currentEntered.countDown();
                if(currentRelease!=null)try { if(!currentRelease.await(20,TimeUnit.SECONDS))throw new IllegalStateException("upstream gate timeout"); }catch(InterruptedException ex){Thread.currentThread().interrupt();throw new IllegalStateException(ex);}
                byte[] body=upstreamBody.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type","application/json");
                exchange.sendResponseHeaders(upstreamStatus,body.length);
                try(var out=exchange.getResponseBody()){out.write(body);}
            });server.start();return server;
        }catch(Exception ex){throw new ExceptionInInitializerError(ex);}
    }
    @TestConfiguration(proxyBeanMethods=false) static class Infrastructure {
        @Bean @Primary YoutubeVideoMetadataClient auditYoutubeClient() {
            return new YoutubeVideoMetadataClient(RestClient.builder().baseUrl("http://127.0.0.1:"+upstream.getAddress().getPort()).build(),"fixture-key");
        }
    }
    @AfterAll static void closeUpstream(){upstream.stop(0);upstreamExecutor.shutdownNow();}
    @Autowired MemberRepository members;
    @Autowired StudyRoomService rooms;
    @Autowired StudyRoomPlaylistService playlist;
    @Autowired StudyRoomOwnerConnectionRegistry registry;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean StringRedisTemplate redis;
    @LocalServerPort int port;
    final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    UUID owner,guest;Long room;String cookie;final List<String> connections=new ArrayList<>();
    static final String VIDEO="dQw4w9WgXcQ";
    String key(UUID id){return "studyroom:youtube-metadata:attempt:"+id;}
    UUID member(){String id=UUID.randomUUID().toString();return members.saveAndFlush(Member.createOAuthMember(id+"@example.test","audit",null,OAuthProvider.GOOGLE,id)).getId();}
    Long room(UUID id){String connection=UUID.randomUUID().toString();registry.connected(connection,id);connections.add(connection);Long result=rooms.create(id,new StudyRoomCreateRequest("audit21","isolated fixture",5)).id();playlist.changeWatchSettings(result,id,new WatchSettingsRequest(true));return result;}
    @BeforeEach void setup()throws Exception {
        externalCalls.set(0);upstreamBody="{\"items\":[]}";upstreamStatus=200;entered=null;release=null;
        owner=member();guest=member();room=room(owner);rooms.join(room,guest);cookie=login(guest);
    }
    @AfterEach void cleanup(){if(release!=null)release.countDown();connections.forEach(registry::disconnected);}
    String login(UUID id)throws Exception {
        var response=send("/__test/session/"+id,null,null);
        assertThat(response.statusCode()).isEqualTo(204);
        return response.headers().allValues("set-cookie").stream().map(v->v.split(";",2)[0]).filter(v->v.startsWith("JSESSIONID=")).findFirst().orElseThrow();
    }
    HttpResponse<String> send(String path,String session,String body)throws Exception {
        var b=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).timeout(Duration.ofSeconds(25)).POST(body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body));
        if(session!=null)b.header("Cookie",session);if(body!=null)b.header("Content-Type","application/json");
        return http.send(withCsrf(b.build()),HttpResponse.BodyHandlers.ofString());
    }
    int add(Long target,String session,String url)throws Exception {return send("/api/study-rooms/"+target+"/playlist/items",session,"{\"url\":\""+url+"\"}").statusCode();}
    int add()throws Exception{return add(room,cookie,"https://youtu.be/"+VIDEO);}
    void noWrites(){assertThat(jdbc.queryForObject("select count(*) from study_room_playlist_items where room_id=?",Long.class,room)).isZero();assertThat(jdbc.queryForObject("select count(*) from study_room_video_request_cooldowns where room_id=?",Long.class,room)).isZero();}
    @Test void sequentialLimitAndNaturalExpiryWithoutSlidingWindow()throws Exception {
        assertThat(redis.hasKey(key(guest))).isFalse();assertThat(add()).isEqualTo(422);
        long first=redis.getExpire(key(guest),TimeUnit.MILLISECONDS);assertThat(first).isBetween(55000L,60000L);
        Thread.sleep(1100);
        for(int i=2;i<=10;i++)assertThat(add()).isEqualTo(422);
        long later=redis.getExpire(key(guest),TimeUnit.MILLISECONDS);assertThat(later).isLessThan(first-900);
        assertThat(add()).isEqualTo(429);assertThat(externalCalls.get()).isEqualTo(10);assertThat(redis.opsForValue().get(key(guest))).isEqualTo("11");noWrites();
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(65);
        while(Boolean.TRUE.equals(redis.hasKey(key(guest)))&&System.nanoTime()<deadline)Thread.sleep(200);
        assertThat(redis.hasKey(key(guest))).isFalse();assertThat(add()).isEqualTo(422);assertThat(redis.opsForValue().get(key(guest))).isEqualTo("1");assertThat(externalCalls.get()).isEqualTo(11);noWrites();
        System.out.printf("AUDIT21 TTL first=%dms later=%dms expired naturally; calls before reset=10 after=11 Redis=%s%n",first,later,redisContainer.execInContainer("redis-server","--version").getStdout());
    }
    @Test void twentyFourParallelHttpAttemptsPermitExactlyTenExternalCalls()throws Exception {
        try(var pool=Executors.newFixedThreadPool(24)) {
            var start=new CountDownLatch(1);List<Future<Integer>> results=new ArrayList<>();
            for(int i=0;i<24;i++)results.add(pool.submit(()->{start.await();return add();}));start.countDown();
            List<Integer> statuses=new ArrayList<>();for(var f:results)statuses.add(f.get(40,TimeUnit.SECONDS));
            assertThat(statuses.stream().filter(s->s==422).count()).isEqualTo(10);assertThat(statuses.stream().filter(s->s==429).count()).isEqualTo(14);
            assertThat(externalCalls.get()).isEqualTo(10);assertThat(redis.opsForValue().get(key(guest))).isEqualTo("24");noWrites();System.out.println("AUDIT21 parallel HTTP=24 external=10 status422=10 status429=14");
        }
    }
    @Test void memberIsolationAndSameMemberAcrossRooms()throws Exception {
        for(int i=0;i<10;i++)assertThat(add()).isEqualTo(422);
        assertThat(add(room,login(owner),"https://youtu.be/"+VIDEO)).isEqualTo(422);
        rooms.leave(room,guest);Long other=room(member());rooms.join(other,guest);
        assertThat(add(other,cookie,"https://youtu.be/"+VIDEO)).isEqualTo(429);assertThat(externalCalls.get()).isEqualTo(11);noWrites();
    }
    @Test void invalidUrlAndNonmemberNeverConsumeAttemptOrCallUpstream()throws Exception {
        assertThat(add(room,cookie,"https://example.test/not-youtube")).isEqualTo(400);
        UUID outsider=member();assertThat(add(room,login(outsider),"https://youtu.be/"+VIDEO)).isEqualTo(403);
        assertThat(redis.hasKey(key(guest))).isFalse();assertThat(redis.hasKey(key(outsider))).isFalse();assertThat(externalCalls.get()).isZero();noWrites();
    }
    @Test void upstreamFailureConsumesAttemptWithoutSuccessCooldown()throws Exception {
        upstreamStatus=500;assertThat(add()).isEqualTo(503);assertThat(externalCalls.get()).isEqualTo(1);assertThat(redis.opsForValue().get(key(guest))).isEqualTo("1");noWrites();
    }
    @Test void redisOutageFailsClosedAndRecovers()throws Exception {
        assertThat(add()).isEqualTo(422);
        redisContainer.getDockerClient().pauseContainerCmd(redisContainer.getContainerId()).exec();
        try {assertThat(add()).isEqualTo(503);assertThat(externalCalls.get()).isEqualTo(1);noWrites();}
        finally {redisContainer.getDockerClient().unpauseContainerCmd(redisContainer.getContainerId()).exec();}
        assertThat(add()).isEqualTo(422);assertThat(externalCalls.get()).isEqualTo(2);noWrites();
    }
    @Test void stoppedRedisConnectionFailsClosedAndReconnects()throws Exception {
        assertThat(add()).isEqualTo(422);
        redisContainer.getDockerClient().stopContainerCmd(redisContainer.getContainerId()).withTimeout(2).exec();
        try {assertThat(add()).isEqualTo(503);assertThat(externalCalls.get()).isEqualTo(1);noWrites();}
        finally {redisContainer.getDockerClient().startContainerCmd(redisContainer.getContainerId()).exec();}
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);boolean ready=false;
        while(!ready&&System.nanoTime()<deadline){try {redis.hasKey(key(guest));ready=true;}catch(org.springframework.dao.DataAccessException ex){Thread.sleep(200);}}
        assertThat(ready).isTrue();assertThat(add()).isEqualTo(422);assertThat(externalCalls.get()).isEqualTo(2);noWrites();
    }
    @Test void nullRedisResultFailsClosedThenRecovery()throws Exception {
        doReturn(null).when(redis).execute(any(RedisScript.class),anyList(),eq("60"));
        try {assertThat(add()).isEqualTo(503);assertThat(externalCalls.get()).isZero();noWrites();}
        finally {reset(redis);}
        assertThat(add()).isEqualTo(422);assertThat(externalCalls.get()).isEqualTo(1);
    }
    static String validBody(){return "{\"items\":[{\"id\":\""+VIDEO+"\",\"snippet\":{\"title\":\"fixture\",\"channelTitle\":\"fixture\",\"liveBroadcastContent\":\"none\"},\"status\":{\"privacyStatus\":\"public\",\"embeddable\":true},\"contentDetails\":{\"duration\":\"PT1M\"}}]}";}
    @Test void membershipRevokedDuringExternalCallIsRecheckedUnderFinalLock()throws Exception {
        upstreamBody=validBody();entered=new CountDownLatch(1);release=new CountDownLatch(1);
        try(var pool=Executors.newSingleThreadExecutor()){
            var result=pool.submit(()->add());assertThat(entered.await(10,TimeUnit.SECONDS)).isTrue();
            try {rooms.leave(room,guest);}finally {release.countDown();}
            assertThat(result.get(15,TimeUnit.SECONDS)).isEqualTo(403);noWrites();assertThat(externalCalls.get()).isEqualTo(1);
        }
    }
    @Test void successfulRegistrationRecordsCooldownAndNextRequestStopsBeforeUpstream()throws Exception {
        upstreamBody=validBody();assertThat(add()).isEqualTo(201);
        assertThat(jdbc.queryForObject("select count(*) from study_room_playlist_items where room_id=?",Long.class,room)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from study_room_video_request_cooldowns where room_id=? and member_id=?",Long.class,room,guest)).isEqualTo(1);
        assertThat(add(room,cookie,"https://youtu.be/jNQXAC9IVRw")).isEqualTo(429);assertThat(externalCalls.get()).isEqualTo(1);
    }
}
