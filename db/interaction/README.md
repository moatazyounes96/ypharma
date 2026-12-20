# Drug interaction data (DDInter 2.0)

Source: DDInter 2.0, https://ddinter2.scbdd.com (CC BY-NC-SA 4.0, non-commercial use only,
attribution and ShareAlike). Downloaded 2026-11-29 from the public CSV files on its download page.
Run the files in order (01 .. 06). All inserts are idempotent (on conflict do nothing).

- Only pairs whose two drugs both map to catalog ingredients are loaded.
- Name mapping uses exact and high-confidence matches only. Weak matches (needs_review) are in
  interaction_aliases but never used. Unmapped drugs show "cannot check" in the app.
- Absence of a pair does not mean there is no interaction. Level "Unknown" means an interaction
  is listed without a severity.
- Tables are RLS-locked. The app calls the security-definer function check_interactions(ids).
