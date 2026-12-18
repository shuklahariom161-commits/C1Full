-- Campus One – MITS Gwalior: Stage 1 Baseline Schema
-- Preserves existing Stage 1 tables, enums, indexes, and foreign keys.

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'UserRole') THEN
    CREATE TYPE "UserRole" AS ENUM ('STUDENT', 'FACULTY', 'ALUMNI', 'ADMIN');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'ChatType') THEN
    CREATE TYPE "ChatType" AS ENUM ('ONE_TO_ONE', 'GROUP', 'COMMUNITY');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'MessageStatus') THEN
    CREATE TYPE "MessageStatus" AS ENUM ('SENT', 'DELIVERED', 'READ');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'MediaType') THEN
    CREATE TYPE "MediaType" AS ENUM ('IMAGE', 'PDF', 'VIDEO', 'AUDIO', 'DOCUMENT');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'UpdateVisibility') THEN
    CREATE TYPE "UpdateVisibility" AS ENUM ('PERSONAL', 'BRANCH', 'FACULTY', 'CENTRAL');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'NotificationType') THEN
    CREATE TYPE "NotificationType" AS ENUM (
      'SYSTEM_ANNOUNCEMENT',
      'GROUP_INVITATION',
      'COLLEGE_ALERT',
      'DIRECT_MESSAGE',
      'MENTION'
    );
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS "users" (
  "id" UUID NOT NULL,
  "cognito_sub" TEXT NOT NULL,
  "email" TEXT NOT NULL,
  "full_name" TEXT,
  "role" "UserRole" NOT NULL,
  "branch" TEXT,
  "semester" TEXT,
  "enrollment_no" TEXT,
  "avatar_url" TEXT,
  "bio" TEXT,
  "designation" TEXT,
  "office_hours" TEXT,
  "graduation_year" TEXT,
  "current_company_role" TEXT,
  "is_open_to_mentorship" BOOLEAN NOT NULL DEFAULT false,
  "profile_completed" BOOLEAN NOT NULL DEFAULT false,
  "is_online" BOOLEAN NOT NULL DEFAULT false,
  "last_seen" TIMESTAMP(3),
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "users_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "trusted_role_records" (
  "id" UUID NOT NULL,
  "email" TEXT NOT NULL,
  "assigned_role" "UserRole" NOT NULL,
  "department" TEXT,
  "notes" TEXT,
  "is_active" BOOLEAN NOT NULL DEFAULT true,
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "trusted_role_records_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "chats" (
  "id" UUID NOT NULL,
  "chat_type" "ChatType" NOT NULL,
  "name" TEXT,
  "description" TEXT,
  "created_by" UUID NOT NULL,
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "chats_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "chat_members" (
  "id" UUID NOT NULL,
  "chat_id" UUID NOT NULL,
  "user_id" UUID NOT NULL,
  "joined_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "is_admin" BOOLEAN NOT NULL DEFAULT false,
  "last_read_message_id" UUID,
  CONSTRAINT "chat_members_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "messages" (
  "id" UUID NOT NULL,
  "chat_id" UUID NOT NULL,
  "sender_id" UUID NOT NULL,
  "content" TEXT,
  "media_url" TEXT,
  "media_type" "MediaType",
  "status" "MessageStatus" NOT NULL DEFAULT 'SENT',
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  "updated_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "messages_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "updates" (
  "id" UUID NOT NULL,
  "user_id" UUID NOT NULL,
  "content" TEXT NOT NULL,
  "media_url" TEXT,
  "media_type" "MediaType",
  "visibility" "UpdateVisibility" NOT NULL,
  "expires_at" TIMESTAMP(3),
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "updates_pkey" PRIMARY KEY ("id")
);

CREATE TABLE IF NOT EXISTS "notifications" (
  "id" UUID NOT NULL,
  "user_id" UUID NOT NULL,
  "title" TEXT NOT NULL,
  "body" TEXT NOT NULL,
  "notification_type" "NotificationType" NOT NULL,
  "reference_id" TEXT,
  "is_read" BOOLEAN NOT NULL DEFAULT false,
  "created_at" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT "notifications_pkey" PRIMARY KEY ("id")
);

CREATE UNIQUE INDEX IF NOT EXISTS "users_cognito_sub_key" ON "users"("cognito_sub");
CREATE UNIQUE INDEX IF NOT EXISTS "users_email_key" ON "users"("email");
CREATE UNIQUE INDEX IF NOT EXISTS "users_enrollment_no_key" ON "users"("enrollment_no");
CREATE INDEX IF NOT EXISTS "users_role_idx" ON "users"("role");
CREATE INDEX IF NOT EXISTS "users_branch_idx" ON "users"("branch");
CREATE INDEX IF NOT EXISTS "users_is_online_idx" ON "users"("is_online");

CREATE UNIQUE INDEX IF NOT EXISTS "trusted_role_records_email_key" ON "trusted_role_records"("email");
CREATE INDEX IF NOT EXISTS "trusted_role_records_assigned_role_is_active_idx" ON "trusted_role_records"("assigned_role", "is_active");

CREATE INDEX IF NOT EXISTS "chats_chat_type_idx" ON "chats"("chat_type");
CREATE INDEX IF NOT EXISTS "chats_created_by_idx" ON "chats"("created_by");

CREATE UNIQUE INDEX IF NOT EXISTS "chat_members_chat_id_user_id_key" ON "chat_members"("chat_id", "user_id");
CREATE INDEX IF NOT EXISTS "chat_members_user_id_idx" ON "chat_members"("user_id");
CREATE INDEX IF NOT EXISTS "chat_members_chat_id_idx" ON "chat_members"("chat_id");

CREATE INDEX IF NOT EXISTS "messages_chat_id_created_at_idx" ON "messages"("chat_id", "created_at");
CREATE INDEX IF NOT EXISTS "messages_sender_id_idx" ON "messages"("sender_id");

CREATE INDEX IF NOT EXISTS "updates_visibility_created_at_idx" ON "updates"("visibility", "created_at");
CREATE INDEX IF NOT EXISTS "updates_user_id_idx" ON "updates"("user_id");
CREATE INDEX IF NOT EXISTS "updates_expires_at_idx" ON "updates"("expires_at");

CREATE INDEX IF NOT EXISTS "notifications_user_id_is_read_created_at_idx" ON "notifications"("user_id", "is_read", "created_at");

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chats_created_by_fkey') THEN
    ALTER TABLE "chats" ADD CONSTRAINT "chats_created_by_fkey"
      FOREIGN KEY ("created_by") REFERENCES "users"("id") ON DELETE RESTRICT ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chat_members_chat_id_fkey') THEN
    ALTER TABLE "chat_members" ADD CONSTRAINT "chat_members_chat_id_fkey"
      FOREIGN KEY ("chat_id") REFERENCES "chats"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chat_members_user_id_fkey') THEN
    ALTER TABLE "chat_members" ADD CONSTRAINT "chat_members_user_id_fkey"
      FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chat_members_last_read_message_id_fkey') THEN
    ALTER TABLE "chat_members" ADD CONSTRAINT "chat_members_last_read_message_id_fkey"
      FOREIGN KEY ("last_read_message_id") REFERENCES "messages"("id") ON DELETE SET NULL ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'messages_chat_id_fkey') THEN
    ALTER TABLE "messages" ADD CONSTRAINT "messages_chat_id_fkey"
      FOREIGN KEY ("chat_id") REFERENCES "chats"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'messages_sender_id_fkey') THEN
    ALTER TABLE "messages" ADD CONSTRAINT "messages_sender_id_fkey"
      FOREIGN KEY ("sender_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'updates_user_id_fkey') THEN
    ALTER TABLE "updates" ADD CONSTRAINT "updates_user_id_fkey"
      FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'notifications_user_id_fkey') THEN
    ALTER TABLE "notifications" ADD CONSTRAINT "notifications_user_id_fkey"
      FOREIGN KEY ("user_id") REFERENCES "users"("id") ON DELETE CASCADE ON UPDATE CASCADE;
  END IF;
END $$;
