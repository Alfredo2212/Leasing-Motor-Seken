-- Grant SETTING_HAK to users who already manage users (mirrors MENU/LIMIT access).
INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'SETTING_HAK'
FROM user_menus um
WHERE um.menu_code = 'SETTING_USER'
  AND NOT EXISTS (
    SELECT 1
    FROM user_menus existing
    WHERE existing.user_id = um.user_id
      AND existing.menu_code = 'SETTING_HAK'
  );
