# Supabase Storage для NOVYRA

Эта папка содержит серверную функцию для приватных вложений. Firebase Auth и Firestore остаются основой NOVYRA; Supabase используется только как хранилище файлов.

## Важно

- Bucket `novyra-attachments` должен оставаться **Private**.
- `service_role` / secret key используется только внутри Edge Function. Никогда не добавляйте его в Android-код, `local.properties`, GitHub или APK.
- Функция проверяет Firebase ID token, затем пытается прочитать документ чата или группы через Firestore REST API с этим же токеном. Действующие Firestore Rules должны разрешать чтение родительского документа только участникам.
- Ссылка на файл в сообщении должна быть путём объекта, а не постоянной публичной ссылкой. Для просмотра функция выдаёт короткоживущую ссылку после повторной проверки участника.

## Развёртывание из корня репозитория в PowerShell

Нужен Supabase CLI и вход в свой Supabase аккаунт.

```powershell
npx supabase login
npx supabase link --project-ref mcxhxpiksobulixyuwfd
npx supabase functions deploy novyra-attachments --no-verify-jwt
```

В проекте уже задан Firebase Project ID `novyra-48510`. Если Firebase Project ID изменится, задайте новый секрет:

```powershell
npx supabase secrets set FIREBASE_PROJECT_ID=novyra-48510
```

Supabase предоставляет функции серверные переменные проекта. Если при запуске функция сообщает, что не настроен Storage, проверьте серверные переменные проекта в Supabase Dashboard. Не копируйте секретный ключ в приложение.

## Действия функции

- `create-upload`: проверяет участника личного или группового чата и создаёт одноразовый токен загрузки.
- `create-download`: проверяет участника чата и создаёт ссылку просмотра на 5 минут.

## Текущий статус

Серверная часть добавлена. Android-код загрузки и отображения вложений пока не переключён на эту функцию. До завершения Android-интеграции не удаляйте Firebase Storage dependency и существующие файлы/правила.
