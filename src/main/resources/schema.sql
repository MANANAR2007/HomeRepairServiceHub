CREATE UNIQUE INDEX IF NOT EXISTS uk_customer_profiles_email_lower
    ON customer_profiles (LOWER(email));
