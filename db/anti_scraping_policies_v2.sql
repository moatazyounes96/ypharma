-- ==============================================================================
-- pharmadex (eda-drugs-b) — database hardening, revision 3
-- Supersedes db/anti_scraping_policies_v2.sql (revision 2)
--
-- WHY THIS FILE EXISTS
-- The v1 script enabled RLS and then wrote "USING (true)" on both tables, which
-- authorises every read and protects nothing. The only real limit left was the
-- dashboard max_rows setting, which v1 only mentioned in a comment.
--
-- WHAT CHANGED IN REVISION 3 (F12)
-- Revision 2 dropped the USING (true) policies but replaced them with nothing:
-- Part B was a commented-out deny-all, so the file no longer contained a policy
-- that could be reviewed or tested. Revision 3 writes REAL predicates instead:
-- a row is readable only when it belongs to one of the four public catalog
-- categories, and only through a bounded, non-write path. The deny-all variant is
-- kept as an optional second step for after the app reads through the RPC.
--
-- READ THIS BEFORE RUNNING PART B
-- Part A is safe to run today.
-- Part B1 replaces the v1 USING (true) policies with real predicates and keeps
-- direct PostgREST reads working for the 0.1.44-0.1.46 app.
-- Part B2 removes anonymous direct table access entirely. The app in 0.1.44
-- queries public.search_idx and public.packages directly through PostgREST, so
-- running B2 before that code is switched to the search_catalog RPC will break
-- the cloud catalog. Run Part A now, ship the app change, then run B2.
-- ==============================================================================


-- ==============================================================================
-- PART A — safe to run immediately
-- ==============================================================================

-- A1. Make the safer RPC path the supported one.
--     SECURITY DEFINER without a pinned search_path lets a caller shadow the objects the
--     function resolves. Pin it, and stop PUBLIC from executing it by default.
CREATE OR REPLACE FUNCTION public.search_catalog(
    search_term text,
    cat_filter text DEFAULT NULL,
    max_results int DEFAULT 25
)
RETURNS SETOF public.search_idx
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    clamped int := LEAST(GREATEST(COALESCE(max_results, 25), 1), 30);
BEGIN
    -- Require a category or at least two characters; never allow an open full-table scan.
    IF cat_filter IS NULL AND length(trim(COALESCE(search_term, ''))) < 2 THEN
        RETURN;
    END IF;

    RETURN QUERY
    SELECT *
    FROM public.search_idx
    WHERE (cat_filter IS NULL OR category = cat_filter)
      AND (
            search_term IS NULL
            OR trade_name_en ILIKE '%' || search_term || '%'
            OR s_en ILIKE '%' || search_term || '%'
            OR s_ar ILIKE '%' || search_term || '%'
          )
    ORDER BY row_no ASC
    LIMIT clamped;
END;
$$;

REVOKE ALL ON FUNCTION public.search_catalog(text, text, int) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.search_catalog(text, text, int) TO anon;

-- A2. PostgREST row ceiling. This is a dashboard setting, not SQL:
--     Project Settings -> API -> Max Rows = 50. Confirm it, then rely on it.

-- A3. Keep writes off the anon path (unchanged from v1, restated so this file is complete).
REVOKE INSERT, UPDATE, DELETE, TRUNCATE ON public.search_idx FROM anon, authenticated;
REVOKE INSERT, UPDATE, DELETE, TRUNCATE ON public.packages FROM anon, authenticated;


-- ==============================================================================
-- PART B1 — real predicates, replacing the v1 "USING (true)" policies
-- Safe to run now: the app keeps reading the two tables directly, but only the
-- four public catalog categories are visible, and only to anon/authenticated.
-- ==============================================================================

ALTER TABLE public.search_idx ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.packages ENABLE ROW LEVEL SECURITY;

-- Drop the v1 policies that authorised everything.
DROP POLICY IF EXISTS "Allow bounded reads on search_idx" ON public.search_idx;
DROP POLICY IF EXISTS "Allow item detail reads on packages" ON public.packages;

-- search_idx: a row is readable only if it belongs to a published catalog category.
-- Anything else (internal, draft, future category) is invisible to the API.
CREATE POLICY "search_idx_public_categories" ON public.search_idx
    FOR SELECT
    TO anon, authenticated
    USING (
        category IN ('drugs', 'cosmetics', 'biocides', 'biological')
        AND trade_name_en IS NOT NULL
        AND length(btrim(trade_name_en)) > 0
    );

-- packages: same category allow-list, and the row must carry a trade name.
-- (No column-level secrecy is claimed here; this is a scope predicate, not a filter
--  on the leaflet text, which is public regulatory content.)
CREATE POLICY "packages_public_categories" ON public.packages
    FOR SELECT
    TO anon, authenticated
    USING (
        category IN ('drugs', 'cosmetics', 'biocides', 'biological')
        AND trade_name_en IS NOT NULL
        AND length(btrim(trade_name_en)) > 0
    );

-- No INSERT/UPDATE/DELETE policy is created for anon or authenticated: with RLS on,
-- the absence of a policy denies the write, on top of the A3 revokes.


-- ==============================================================================
-- PART B2 — optional, run ONLY after the app reads through search_catalog (0.1.46+)
-- ==============================================================================

-- B2. Deny by default: drop the scoped policies above and keep no anon policy at all.
--     With RLS on and no matching policy, anon reads nothing directly. The RPC in Part A
--     runs as the function owner, so it keeps working without any anon grant on the tables.
--
-- DROP POLICY IF EXISTS "search_idx_public_categories" ON public.search_idx;
-- DROP POLICY IF EXISTS "packages_public_categories" ON public.packages;
--
-- REVOKE SELECT ON public.search_idx FROM anon;
-- REVOKE SELECT ON public.packages FROM anon;
--
-- -- Optional extra backstop for the two tables nobody should read directly:
-- -- ALTER TABLE public.search_idx FORCE ROW LEVEL SECURITY;
-- -- ALTER TABLE public.packages FORCE ROW LEVEL SECURITY;
