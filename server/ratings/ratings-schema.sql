-- Missing base DDL for server/ratings/Ratings.php
CREATE TABLE IF NOT EXISTS yp_rating_revisions (
  drug_id VARCHAR(64) NOT NULL,
  information_revision CHAR(64) NOT NULL,
  accepting_ratings TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (drug_id, information_revision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS yp_information_ratings (
  user_id VARCHAR(64) NOT NULL,
  drug_id VARCHAR(64) NOT NULL,
  information_revision CHAR(64) NOT NULL,
  rating TINYINT UNSIGNED NOT NULL CHECK (rating BETWEEN 1 AND 5),
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (user_id, drug_id, information_revision),
  KEY idx_ratings_drug_rev (drug_id, information_revision),
  KEY idx_ratings_user_updated (user_id, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
