\set ON_ERROR_STOP on
-- 由表 owner 或有授权权限的角色执行：psql -v app_role=应用角色 -f 本文件
\if :{?app_role}
\else
DO $$ BEGIN RAISE EXCEPTION '必须用 -v app_role=应用角色 指定应用角色'; END $$;
\endif

BEGIN;
GRANT SELECT, INSERT, UPDATE ON TABLE public.gak_user_recovery_binding TO :"app_role";
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.gak_password_reset_challenge TO :"app_role";
COMMIT;
