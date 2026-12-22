-- Mã hành chính KHÔNG duy nhất qua các thời kỳ: 26737 là phường Đa Kao trước 1/7/2025
-- nhưng là phường Tân Định sau đó. Vì vậy khoá tự nhiên là (era, level, code).
CREATE TABLE admin_unit (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    era             text   NOT NULL CHECK (era IN ('OLD', 'NEW')),
    level           text   NOT NULL CHECK (level IN ('PROVINCE', 'DISTRICT', 'WARD')),
    code            text   NOT NULL,              -- text để giữ số 0 ở đầu, ví dụ '01'
    name            text   NOT NULL,
    name_normalized text   NOT NULL,
    parent_id       bigint REFERENCES admin_unit (id),
    UNIQUE (era, level, code),
    CHECK (NOT (era = 'NEW' AND level = 'DISTRICT')),
    CHECK ((level = 'PROVINCE') = (parent_id IS NULL))
);

CREATE INDEX admin_unit_name_idx ON admin_unit (era, level, name_normalized);
CREATE INDEX admin_unit_parent_idx ON admin_unit (parent_id);

CREATE TABLE ward_mapping (
    old_ward_id bigint  NOT NULL REFERENCES admin_unit (id),
    new_ward_id bigint  NOT NULL REFERENCES admin_unit (id),
    is_partial  boolean NOT NULL,                 -- phường cũ bị chia cho nhiều phường mới
    source      text    NOT NULL,                 -- văn bản làm căn cứ
    PRIMARY KEY (old_ward_id, new_ward_id)
);

CREATE INDEX ward_mapping_new_idx ON ward_mapping (new_ward_id);
