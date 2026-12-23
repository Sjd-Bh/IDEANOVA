-- IDEANOVA MVP schema (PostgreSQL). Amounts are integer Rials.
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE TYPE user_status AS ENUM ('pending','active','suspended');
CREATE TYPE idea_status AS ENUM ('draft','submitted','under_review','published','rejected','archived');
CREATE TYPE campaign_status AS ENUM ('draft','review','active','successful','failed','cancelled','settling','settled');
CREATE TYPE payment_status AS ENUM ('initiated','pending','verified','failed','refunded','partially_refunded');
CREATE TYPE listing_right_type AS ENUM ('full_assignment','exclusive_license','nonexclusive_license');
CREATE TYPE offer_status AS ENUM ('submitted','countered','accepted','rejected','withdrawn','contracted','completed');

CREATE TABLE users (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), phone VARCHAR(20) UNIQUE NOT NULL,
 display_name VARCHAR(120) NOT NULL, email VARCHAR(255), status user_status NOT NULL DEFAULT 'pending',
 phone_verified_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE user_profiles (
 user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
 bio TEXT, city VARCHAR(100), avatar_key TEXT, identity_verification_status VARCHAR(30) NOT NULL DEFAULT 'not_started'
);
CREATE TABLE ideas (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), owner_id UUID NOT NULL REFERENCES users(id),
 title VARCHAR(180) NOT NULL, slug VARCHAR(220) UNIQUE, category VARCHAR(80) NOT NULL,
 short_description VARCHAR(500) NOT NULL, public_description TEXT NOT NULL,
 private_description TEXT, maturity_level VARCHAR(40), status idea_status NOT NULL DEFAULT 'draft',
 ownership_declaration BOOLEAN NOT NULL DEFAULT false, moderation_note TEXT,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), published_at TIMESTAMPTZ
);
CREATE TABLE idea_files (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), idea_id UUID NOT NULL REFERENCES ideas(id) ON DELETE CASCADE,
 uploader_id UUID NOT NULL REFERENCES users(id), object_key TEXT NOT NULL, original_name TEXT,
 mime_type VARCHAR(120), size_bytes BIGINT, visibility VARCHAR(20) NOT NULL CHECK (visibility IN ('public','restricted','private')),
 sha256 CHAR(64), created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE campaigns (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), idea_id UUID NOT NULL UNIQUE REFERENCES ideas(id),
 title VARCHAR(180) NOT NULL, funding_goal_irr BIGINT NOT NULL CHECK (funding_goal_irr > 0),
 min_contribution_irr BIGINT NOT NULL DEFAULT 10000 CHECK (min_contribution_irr > 0),
 start_at TIMESTAMPTZ, end_at TIMESTAMPTZ NOT NULL, status campaign_status NOT NULL DEFAULT 'draft',
 reward_terms TEXT NOT NULL, refund_policy_version VARCHAR(40) NOT NULL,
 platform_fee_bps INTEGER NOT NULL DEFAULT 0 CHECK (platform_fee_bps BETWEEN 0 AND 10000),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE rewards (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), campaign_id UUID NOT NULL REFERENCES campaigns(id) ON DELETE CASCADE,
 title VARCHAR(160) NOT NULL, description TEXT, minimum_amount_irr BIGINT NOT NULL CHECK (minimum_amount_irr > 0),
 quantity_limit INTEGER, estimated_delivery_at DATE
);
CREATE TABLE contributions (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), campaign_id UUID NOT NULL REFERENCES campaigns(id),
 supporter_id UUID NOT NULL REFERENCES users(id), reward_id UUID REFERENCES rewards(id),
 amount_irr BIGINT NOT NULL CHECK (amount_irr > 0), status VARCHAR(24) NOT NULL DEFAULT 'created',
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE idea_listings (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), idea_id UUID NOT NULL REFERENCES ideas(id),
 seller_id UUID NOT NULL REFERENCES users(id), right_type listing_right_type NOT NULL,
 asking_price_irr BIGINT CHECK (asking_price_irr >= 0), territory VARCHAR(120) NOT NULL DEFAULT 'Iran',
 field_of_use TEXT, exclusivity_scope TEXT, duration_months INTEGER,
 status VARCHAR(24) NOT NULL DEFAULT 'draft', created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE offers (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), listing_id UUID NOT NULL REFERENCES idea_listings(id),
 buyer_id UUID NOT NULL REFERENCES users(id), offered_price_irr BIGINT NOT NULL CHECK (offered_price_irr >= 0),
 terms JSONB NOT NULL DEFAULT '{}'::jsonb, status offer_status NOT NULL DEFAULT 'submitted',
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE contracts (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), offer_id UUID UNIQUE REFERENCES offers(id),
 campaign_id UUID REFERENCES campaigns(id), contract_type VARCHAR(40) NOT NULL,
 version VARCHAR(30) NOT NULL, body_snapshot TEXT NOT NULL, status VARCHAR(24) NOT NULL DEFAULT 'draft',
 party_a_user_id UUID NOT NULL REFERENCES users(id), party_b_user_id UUID NOT NULL REFERENCES users(id),
 signed_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE payments (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id),
 contribution_id UUID REFERENCES contributions(id), offer_id UUID REFERENCES offers(id),
 provider VARCHAR(60) NOT NULL, provider_reference VARCHAR(180) UNIQUE,
 amount_irr BIGINT NOT NULL CHECK (amount_irr > 0), status payment_status NOT NULL DEFAULT 'initiated',
 idempotency_key VARCHAR(120) UNIQUE NOT NULL, verified_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), CHECK (num_nonnulls(contribution_id, offer_id) = 1)
);
CREATE TABLE ledger_entries (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), payment_id UUID REFERENCES payments(id),
 related_type VARCHAR(30) NOT NULL, related_id UUID NOT NULL, account_code VARCHAR(50) NOT NULL,
 direction VARCHAR(6) NOT NULL CHECK (direction IN ('debit','credit')),
 amount_irr BIGINT NOT NULL CHECK (amount_irr > 0), created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE platform_fees (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), payment_id UUID NOT NULL REFERENCES payments(id),
 basis_amount_irr BIGINT NOT NULL, fee_bps INTEGER NOT NULL, fee_amount_irr BIGINT NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE messages (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), sender_id UUID NOT NULL REFERENCES users(id),
 recipient_id UUID NOT NULL REFERENCES users(id), idea_id UUID REFERENCES ideas(id),
 body TEXT NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), read_at TIMESTAMPTZ
);
CREATE TABLE access_grants (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), idea_id UUID NOT NULL REFERENCES ideas(id),
 granted_to UUID NOT NULL REFERENCES users(id), granted_by UUID NOT NULL REFERENCES users(id),
 scope VARCHAR(30) NOT NULL, expires_at TIMESTAMPTZ, revoked_at TIMESTAMPTZ,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE audit_logs (
 id BIGSERIAL PRIMARY KEY, actor_user_id UUID REFERENCES users(id), action VARCHAR(100) NOT NULL,
 entity_type VARCHAR(60) NOT NULL, entity_id UUID, metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_ideas_status_created ON ideas(status, created_at DESC);
CREATE INDEX idx_campaigns_status_end ON campaigns(status, end_at);
CREATE INDEX idx_contributions_campaign ON contributions(campaign_id, status);
CREATE INDEX idx_messages_pair ON messages(sender_id, recipient_id, created_at DESC);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id, created_at DESC);
