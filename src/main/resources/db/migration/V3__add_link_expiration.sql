-- Links that already exist get 30 days from now; new ones always bring their own date.
ALTER TABLE link ADD COLUMN expires_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now() + INTERVAL '30 days';
ALTER TABLE link ALTER COLUMN expires_at DROP DEFAULT;
