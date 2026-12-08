-- 0004: take EXECUTE on dose_approve_ingredient away from every role but service_role.
--
-- The function is SECURITY DEFINER, and its body updates public.dose_rule
-- (review_status = 'approved', ingredient_approved_by = the caller's p_by,
-- ingredient_approved_at = now()) and then upserts public.dose_ingredient_approval,
-- also with the caller's p_by. Revoking the table grants (0003) does not reach it:
-- it writes as its owner. With EXECUTE open to PUBLIC and anon, anyone holding the
-- app's publishable key could approve any rule and sign any name to the approval.
--
-- Idempotent: revoking a privilege that is already revoked is a no-op.

begin;

revoke execute on function public.dose_approve_ingredient(text, text, text) from public;
revoke execute on function public.dose_approve_ingredient(text, text, text) from anon;
revoke execute on function public.dose_approve_ingredient(text, text, text) from authenticated;

grant execute on function public.dose_approve_ingredient(text, text, text) to service_role;

commit;

-- Verification (run after; expect anon_exec and auth_exec false, svc_exec true,
-- and an acl with no leading "=X/" entry):
--   select p.proname, pg_get_userbyid(p.proowner) as owner, p.proacl,
--          has_function_privilege('anon', p.oid, 'EXECUTE') as anon_exec,
--          has_function_privilege('authenticated', p.oid, 'EXECUTE') as auth_exec,
--          has_function_privilege('service_role', p.oid, 'EXECUTE') as svc_exec
--     from pg_proc p join pg_namespace n on n.oid = p.pronamespace
--    where n.nspname = 'public' and p.proname = 'dose_approve_ingredient';
