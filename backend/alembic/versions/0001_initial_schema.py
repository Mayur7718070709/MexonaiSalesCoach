"""initial schema: users, calls, reminders

Revision ID: 0001
Revises:
Create Date: 2026-08-08

"""
from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql

revision = "0001"
down_revision = None
branch_labels = None
depends_on = None


def upgrade() -> None:
    call_status_enum = postgresql.ENUM(
        "pending", "transcribing", "analyzing", "complete", "failed",
        name="callstatus",
    )
    call_status_enum.create(op.get_bind(), checkfirst=True)

    op.create_table(
        "users",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True),
        sa.Column("mobile", sa.String(), nullable=False, unique=True),
        sa.Column("password_hash", sa.String(), nullable=True),
        sa.Column("firebase_uid", sa.String(), nullable=True, unique=True),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )
    op.create_index("ix_users_mobile", "users", ["mobile"])
    op.create_index("ix_users_firebase_uid", "users", ["firebase_uid"])

    op.create_table(
        "calls",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True),
        sa.Column("user_id", postgresql.UUID(as_uuid=True), sa.ForeignKey("users.id"), nullable=False),
        sa.Column("audio_path", sa.String(), nullable=False),
        sa.Column("transcript", sa.Text(), nullable=True),
        sa.Column("sentiment", sa.String(), nullable=True),
        sa.Column("interest_level", sa.Integer(), nullable=True),
        sa.Column("buying_intent", sa.String(), nullable=True),
        sa.Column("talk_ratio", sa.Float(), nullable=True),
        sa.Column("listen_ratio", sa.Float(), nullable=True),
        sa.Column("mistakes", postgresql.ARRAY(sa.String()), nullable=True),
        sa.Column("improvements", postgresql.ARRAY(sa.String()), nullable=True),
        sa.Column("score", sa.Integer(), nullable=True),
        sa.Column("follow_up_date", sa.String(), nullable=True),
        sa.Column("follow_up_time", sa.String(), nullable=True),
        sa.Column("status", call_status_enum, nullable=False, server_default="pending"),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )

    op.create_table(
        "reminders",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True),
        sa.Column("call_id", postgresql.UUID(as_uuid=True), sa.ForeignKey("calls.id"), nullable=False),
        sa.Column("remind_at", sa.DateTime(), nullable=False),
        sa.Column("sent", sa.Boolean(), server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(), nullable=True),
    )


def downgrade() -> None:
    op.drop_table("reminders")
    op.drop_table("calls")
    op.drop_table("users")
    postgresql.ENUM(name="callstatus").drop(op.get_bind(), checkfirst=True)
