-- Defense-in-depth for Supabase Data API exposure:
-- Enable RLS on all public schema tables without anon/authenticated policies
-- so external PostgREST access is denied by default while the Spring Boot DB role (BYPASSRLS) is unaffected.
DO $$
DECLARE
    r RECORD;
BEGIN
    FOR r IN
        SELECT tablename
        FROM pg_tables
        WHERE schemaname = 'public'
          AND tablename <> 'flyway_schema_history'
    LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY;', r.tablename);
    END LOOP;
END $$;
