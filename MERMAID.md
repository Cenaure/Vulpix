```mermaid
---
title: Vulpix DB ER diagram
---
erDiagram
    users {
        UUID id PK
        TEXT username "NOT NULL"
        TEXT email "NOT NULL"
        TEXT password_hash "NOT NULL"
        UUID avatar_img
        TIMESTAMPTZ created_at "NOT NULL, DEFAULT now()"
        TIMESTAMPTZ deactivated_at
        TIMESTAMPTZ last_login_at
        TIMESTAMPTZ last_seen_at
    }

    sessions {
        UUID id PK
        UUID user_id FK "NOT NULL"
        TEXT refresh_token_hash UK "NOT NULL"
        TEXT device_info "NOT NULL"
        TIMESTAMPTZ created_at "NOT NULL, DEFAULT now()"
        TIMESTAMPTZ expires_at "NOT NULL"
        TIMESTAMPTZ revoked_at
    }

    applications {
        UUID id PK
        UUID user_id FK "NOT NULL"
        TEXT name "NOT NULL"
        BIGINT played_seconds "NOT NULL, DEFAULT 0"
        UUID background_img
        UUID logo_img
        UUID icon_img
        UUID cover_img
        BOOLEAN is_private "NOT NULL, DEFAULT FALSE"
        TEXT proton_version "NOT NULL"
        TEXT launch_options
        TIMESTAMPTZ added_at "NOT NULL, DEFAULT now()"
    }

    collections {
        UUID id PK
        UUID user_id FK "NOT NULL"
        TEXT name "NOT NULL"
    }

    collection_applications {
        UUID collection_id PK, FK "NOT NULL"
        UUID application_id PK, FK "NOT NULL"
    }

    play_sessions {
        UUID id PK
        UUID application_id FK "NOT NULL"
        TIMESTAMPTZ started_at "NOT NULL, DEFAULT now()"
        TIMESTAMPTZ finished_at
    }

    friendships {
        UUID id PK
        UUID user_id_from FK "NOT NULL"
        UUID user_id_to FK "NOT NULL"
        TIMESTAMPTZ created_at "NOT NULL, DEFAULT now()"
        TIMESTAMPTZ accepted_at
    }

    chats {
        UUID id PK
        UUID user_a_id FK "NOT NULL"
        UUID user_b_id FK "NOT NULL"
        TIMESTAMPTZ user_a_last_read_at
        TIMESTAMPTZ user_b_last_read_at
        TIMESTAMPTZ created_at "NOT NULL, DEFAULT now()"
    }

    messages {
        UUID id PK
        UUID chat_id FK "NOT NULL"
        UUID author_id FK "NOT NULL"
        TEXT content "NOT NULL"
        TIMESTAMPTZ sent_at "NOT NULL, DEFAULT now()"
    }

    users ||..o{ sessions : "authenticates via"
    users ||..o{ applications : "owns"
    users ||..o{ collections : "creates"
    collections ||--o{ collection_applications : "contains"
    applications ||--o{ collection_applications : "belongs to"
    applications ||..o{ play_sessions : "is played in"
    users ||..o{ friendships : "sends"
    users ||..o{ friendships : "receives"
    users ||..o{ chats : "is user_a in"
    users ||..o{ chats : "is user_b in"
    chats ||..o{ messages : "has"
    users ||..o{ messages : "writes"
```
