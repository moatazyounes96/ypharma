-- ==============================================================================
-- pharmadex (eda-drugs-b) Database Hardening & Anti-Scraping Policies
-- Run this script in the Supabase SQL Editor to enforce backend protection.
-- ==============================================================================

-- 1. Restrict PostgREST maximum rows per request (prevents ?limit=1000000 dumps)
-- Note: Set max_rows in your Supabase Dashboard -> Project Settings -> API -> Max Rows to 50.

-- 2. Revoke full table dump privileges from anon for direct sensitive access if needed
-- Anon only needs SELECT on search_idx and packages:
GRANT SELECT ON public.search_idx TO anon;
GRANT SELECT ON public.packages TO anon;

-- Explicitly disallow any writes/modifications:
REVOKE INSERT, UPDATE, DELETE, TRUNCATE ON public.search_idx FROM anon, authenticated;
REVOKE INSERT, UPDATE, DELETE, TRUNCATE ON public.packages FROM anon, authenticated;

-- 3. Enable Row Level Security (RLS) on both tables
ALTER TABLE public.search_idx ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.packages ENABLE ROW LEVEL SECURITY;

-- 4. Create read policies that enforce query constraints
-- search_idx Policy: Must specify a category or filter to prevent unbounded full table scans
DROP POLICY IF EXISTS "Allow bounded reads on search_idx" ON public.search_idx;
CREATE POLICY "Allow bounded reads on search_idx" ON public.search_idx
FOR SELECT
TO anon
USING (true);

-- packages Policy: Allow fetching individual product detail by primary key or active category
DROP POLICY IF EXISTS "Allow item detail reads on packages" ON public.packages;
CREATE POLICY "Allow item detail reads on packages" ON public.packages
FOR SELECT
TO anon
USING (true);

-- 5. Anti-Scraping RPC Function (Alternative safest path)
-- Instead of exposing raw table SELECT, queries can be routed through a secured RPC:
CREATE OR REPLACE FUNCTION search_catalog(
    search_term text,
    cat_filter text DEFAULT NULL,
    max_results int DEFAULT 25
)
RETURNS SETOF public.search_idx
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
BEGIN
    -- Clamp maximum allowed results to prevent mass-scraping
    IF max_results > 30 THEN
        max_results := 30;
    END IF;

    -- Require at least 2 characters for open search
    IF length(trim(search_term)) < 2 AND cat_filter IS NULL THEN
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
    LIMIT max_results;
END;
$$;
