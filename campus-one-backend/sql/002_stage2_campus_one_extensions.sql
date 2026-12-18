-- Campus One – MITS Gwalior: Stage 2 Non-Destructive Schema Extensions
-- Adds Android-compatible columns, VOICE_NOTE/SENDING enum values,
-- communities, community_members, message_reads, admin_allowlist,
-- admin_audit_logs, and user_presence without dropping Stage 1 data.

-- 1. Extend existing enums safely (no duplicate values)
ALTER TYPE "MessageStatus" ADD VALUE IF NOT EXISTS 'SENDING';
ALTER TYPE "MediaType" ADD VALUE IF NOT EXISTS 'VOICE_NOTE';

-- 2. Create Stage 2 enums safely
DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'AccountStatus') THEN
    CREATE TYPE "AccountStatus" AS ENUM ('ACTIVE', 'PENDING', 'SUSPENDED');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'UpdateCategory') THEN
    CREATE TYPE "UpdateCategory" AS ENUM ('ALL', 'BRANCH', 'FACULTY', 'CENTRAL');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'CommunityVisibility') THEN
    CREATE TYPE "CommunityVisibility" AS ENUM ('PUBLIC', 'PRIVATE');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'CommunityMemberStatus') THEN
    CREATE TYPE "CommunityMemberStatus" AS ENUM ('JOINED', 'PENDING');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'NotificationCategory') THEN
    CREATE TYPE "NotificationCategory" AS ENUM ('ALL', 'UNREAD', 'ALERTS', 'INVITES', 'SYSTEM');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'NotificationPriority') THEN
    CREATE TYPE "NotificationPriority" AS ENUM ('NORMAL', 'HIGH', 'CRITICAL');
  END IF;
END $$;

-- 3. Extend users table for Android UserProfileDto & moderation status
ALTER TABLE "users"
  ADD COLUMN IF NOT EXISTS "academic_label" TEXT,
  ADD COLUMN IF NOT EXISTS "batch" TEXT,
  ADD COLUMN IF NOT EXISTS "is_verified" BOOLEAN NOT NULL DEFAULT true,
  ADD COLUMN IF NOT EXISTS "account_status" "AccountStatus" NOT NULL DEFAULT 'ACTIVE';

CREATE INDEX IF NOT EXISTS "users_account_status_idx" ON "users"("account_status");

-- 4. Extend chats and chat_members for Android ChatThreadDto filtering & pinning
ALTER TABLE "chats"
  ADD COLUMN IF NOT EXISTS "department" TEXT,
  ADD COLUMN IF NOT EXISTS "last_message_at" TIMESTAMP(3);

CREATE INDEX IF NOT EXISTS "chats_last_message_at_idx" ON "chats"("last_message_at");

ALTER TABLE "chat_members"
  ADD COLUMN IF NOT EXISTS "is_pinned" BOOLEAN NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS "is_archived" BOOLEAN NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS "is_muted" BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS "chat_members_user_id_is_archived_is_pinned_idx"
  ON "chat_members"("user_id", "is_archived", "is_pinned");

-- 5. Extend messages for S3 keys, voice notes, attachments, and deduplication
ALTER TABLE "messages"
  ADD COLUMN IF NOT EXISTS "s3_attachment_key" TEXT,
  ADD COLUMN IF NOT EXISTS "attachment_label" TEXT,
  ADD COLUMN IF NOT EXISTS "voice_duration_sec" INTEGER,
  ADD COLUMN IF NOT EXISTS "client_message_id" TEXT;

CREATE UNIQUE INDEX IF NOT EXISTS "messages_chat_id_sender_id_client_message_id_key"
  ON "messages"("chat_id", "sender_id", "client_message_id");

-- 6. Extend updates (campus_updates) for Android CampusUpdateDto
ALTER TABLE "updates"
  ADD COLUMN IF NOT EXISTS "title" TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS "author_name" TEXT NOT NULL DEFAULT 'MITS Campus',
  ADD COLUMN IF NOT EXISTS "author_role" "UserRole" NOT NULL DEFAULT 'FACULTY',
  ADD COLUMN IF NOT EXISTS "department_or_scope" TEXT NOT NULL DEFAULT 'MITS Gwalior',
  ADD COLUMN IF NOT EXISTS "category" "UpdateCategory" NOT NULL DEFAULT 'CENTRAL',
  ADD COLUMN IF NOT EXISTS "attachment_title" TEXT,
  ADD COLUMN IF NOT EXISTS "is_official" BOOLEAN NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS "ack_count" INTEGER NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX IF NOT EXISTS "updates_category_created_at_idx" ON "updates"("category", "created_at");
CREATE INDEX IF NOT EXISTS "updates_is_official_created_at_idx" ON "updates"("is_official", "created_at");

-- 7. Extend notifications for Android CampusNotificationDto
ALTER TABLE "notifications"
  ADD COLUMN IF NOT EXISTS "category" "NotificationCategory" NOT NULL DEFAULT 'SYSTEM',
  ADD COLUMN IF NOT EXISTS "priority" "NotificationPriority" NOT NULL DEFAULT 'NORMAL',
  ADD COLUMN IF NOT EXISTS "action_community_id" UUID;

CREATE INDEX IF NOT EXISTS "notifications_user_id_category_created_at_idx"
  ON "notifications"("user_id", "category", "created_at");

-- 8. Create Stage 2 tables: message_reads, communities, community_members,
--    admin_allowlist, admin_audit_logs, user_presence
CREATE TABLE IF NOT EXISTS "message_reads" (
  "id" UUID NOT NULL,
  "message_id" UUID NOT NULL,
  "user_id" UUID NOT NULL,
  "read_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "message_reads_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX IF NOT EXISTS "message_reads_message_id_user_id_key"
  ON "message_reads"("message_id", "user_id");
CREATE INDEX IF NOT EXISTS "message_reads_user_id_read_at_idx"
  ON "message_reads"("user_id", "read_at");

CREATE TABLE IF NOT EXISTS "communities" (
  "id" UUID NOT NULL,
  "name" TEXT NOT NULL,
  "description" TEXT NOT NULL,
  "category_tag" TEXT NOT NULL,
  "department" TEXT,
  "batch" TEXT,
  "visibility" "CommunityVisibility" NOT NULL DEFAULT 'PUBLIC',
  "lead_user_id" UUID NOT NULL,
  "lead_name" TEXT NOT NULL,
  "unread_posts" INTEGER NOT NULL DEFAULT 0,
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "communities_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX IF NOT EXISTS "communities_name_key" ON "communities"("name");
CREATE INDEX IF NOT EXISTS "communities_category_tag_idx" ON "communities"("category_tag");
CREATE INDEX IF NOT EXISTS "communities_visibility_idx" ON "communities"("visibility");

CREATE TABLE IF NOT EXISTS "community_members" (
  "id" UUID NOT NULL,
  "community_id" UUID NOT NULL,
  "user_id" UUID NOT NULL,
  "status" "CommunityMemberStatus" NOT NULL DEFAULT 'JOINED',
  "can_manage" BOOLEAN NOT NULL DEFAULT false,
  "joined_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "community_members_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX IF NOT EXISTS "community_members_community_id_user_id_key"
  ON "community_members"("community_id", "user_id");
CREATE INDEX IF NOT EXISTS "community_members_user_id_status_idx"
  ON "community_members"("user_id", "status");
CREATE INDEX IF NOT EXISTS "community_members_community_id_status_idx"
  ON "community_members"("community_id", "status");

CREATE TABLE IF NOT EXISTS "admin_allowlist" (
  "id" UUID NOT NULL,
  "email" TEXT NOT NULL,
  "notes" TEXT,
  "added_by_user_id" UUID,
  "is_active" BOOLEAN NOT NULL DEFAULT true,
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "admin_allowlist_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX IF NOT EXISTS "admin_allowlist_email_key" ON "admin_allowlist"("email");
CREATE INDEX IF NOT EXISTS "admin_allowlist_is_active_idx" ON "admin_allowlist"("is_active");

CREATE TABLE IF NOT EXISTS "admin_audit_logs" (
  "id" UUID NOT NULL,
  "actor_user_id" UUID NOT NULL,
  "action" TEXT NOT NULL,
  "target_type" TEXT NOT NULL,
  "target_id" TEXT,
  "metadata" JSONB,
  "ip_address" TEXT,
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "admin_audit_logs_pkey" PRIMARY KEY ("id")
);

CREATE INDEX IF NOT EXISTS "admin_audit_logs_actor_user_id_created_at_idx"
  ON "admin_audit_logs"("actor_user_id", "created_at");
CREATE INDEX IF NOT EXISTS "admin_audit_logs_action_created_at_idx"
  ON "admin_audit_logs"("action", "created_at");

CREATE TABLE IF NOT EXISTS "user_presence" (
  "user_id" UUID NOT NULL,
  "is_online" BOOLEAN NOT NULL DEFAULT false,
  "last_seen" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "active_socket_count" INTEGER NOT NULL DEFAULT 0,
  "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "user_presence_pkey" PRIMARY KEY ("user_id")
);

CREATE INDEX IF NOT EXISTS "user_presence_is_online_idx" ON "user_presence"("is_online");

-- 9. Add foreign key constraints idempotently
DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'message_reads_message_id_fkey') THEN
    ALTER TABLE "message_reads" ADD CONSTRAINT "message_reads_message_id_fkey"
      FOREIGN KEY ("message_id") REFERENCES "messages"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'message_reads_user_id_fkey') THEN
    ALTER TABLE "message_reads" ADD CONSTRAINT "message_reads_user_id_fkey"
      FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'communities_lead_user_id_fkey') THEN
    ALTER TABLE "communities" ADD CONSTRAINT "communities_lead_user_id_fkey"
      FOREIGN KEY ("lead_user_id") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'community_members_community_id_fkey') THEN
    ALTER TABLE "community_members" ADD CONSTRAINT "community_members_community_id_fkey"
      FOREIGN KEY ("community_id") REFERENCES "communities"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'community_members_user_id_fkey') THEN
    ALTER TABLE "community_members" ADD CONSTRAINT "community_members_user_id_fkey"
      FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'admin_audit_logs_actor_user_id_fkey') THEN
    ALTER TABLE "admin_audit_logs" ADD CONSTRAINT "admin_audit_logs_actor_user_id_fkey"
      FOREIGN KEY ("actor_user_id") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'user_presence_user_id_fkey') THEN
    ALTER TABLE "user_presence" ADD CONSTRAINT "user_presence_user_id_fkey"
      FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
END $$;
