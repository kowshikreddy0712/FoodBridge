-- Add image_url to organizations and food_listings
ALTER TABLE organizations ADD COLUMN image_url VARCHAR(500) NULL;
ALTER TABLE food_listings ADD COLUMN image_url VARCHAR(500) NULL;
