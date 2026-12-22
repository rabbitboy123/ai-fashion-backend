# AI recommendation rules

The product catalog and inventory in PostgreSQL are the source of truth. The recommendation engine filters active products with available variants, scores eligible products, and selects the top three. Gemini may explain the selected items but must not invent products, prices, stock, or attributes. If Gemini is unavailable, return deterministic advice based on the selected real products.

Current scoring weights in `RecommendationEngine`: style 30, color 20, budget 20, occasion 15, gender target 15. Keep API responses tied to verified product and variant data. Changes to ranking policy or business behavior require Product Owner review through `D:/frontend/TEAM_CONTROL/TEAM_OPERATING_MODEL.md`.
