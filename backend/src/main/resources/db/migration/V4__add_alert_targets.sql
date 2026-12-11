ALTER TABLE monitors ADD COLUMN alert_email VARCHAR(254);
ALTER TABLE monitors ADD COLUMN alert_webhook_url VARCHAR(2048);