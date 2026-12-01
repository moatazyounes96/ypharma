CREATE TABLE IF NOT EXISTS yp_information_rating_comments (
user_id char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
drug_id varchar(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
information_revision char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
body text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
status enum('pending','published','rejected') NOT NULL DEFAULT 'pending',
created_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
updated_at timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
PRIMARY KEY(user_id,drug_id,information_revision),
KEY drug_revision_status(drug_id,information_revision,status)
) ENGINE=InnoDB;
