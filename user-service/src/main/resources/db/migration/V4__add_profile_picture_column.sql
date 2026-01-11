-- Add profile_picture_url column to users table
ALTER TABLE users
ADD COLUMN profile_picture_url VARCHAR(500) NULL;

-- Add comment for documentation
COMMENT ON COLUMN users.profile_picture_url IS 'Stores the file path/key for the user profile picture. NULL means no picture.';
