# Cloudflare Workers (price sources)

These are the sources of the two price workers the app calls, kept here so a change does not depend on
copying code out of the Cloudflare dashboard again.

- `prices.js` — worker `pharmadex-prices`, serves `GET /prices?seq=N`: Drug Eye (Egypt rows only, 20s throttle)
  and Chefaa, cached through the catalog database (`get_price_cache` / `price_cache_put`). Used by the app's
  live price sheet for medicines, cosmetics and biocides.
- `cosmetics.js` — worker `pharmadex-cosmetics`: Chefaa, Bloom Pharmacy, Feel22 Egypt and Drug Eye, one row per
  shop with the matched pack, image and description, cached in KV.

Deployment: Cloudflare dashboard, the worker's quick edit, paste the file, Deploy. Bindings and secrets
(`SECRET`, KV namespace) live on the worker in the dashboard and are not part of these files.

`prices.js` and `cosmetics.js` are copied verbatim from the deployed workers. Keep them in step: if you edit
here, deploy the same text, and if you deploy from the dashboard, copy the text back here.
