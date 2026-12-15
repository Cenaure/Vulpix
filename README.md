# Vulpix
Games launcher for windows and linux

Our app is designed for gamers and Linux users, who can use it to run games. The app supports Proton (via the umu-launcher). Vulpix will also feature user accounts and chat functions.

Expected entities: Application, Collection (application folder), User, Session (refresh token), Friendship, PlaySession (in-game time, etc.), Chat, Message

Windows: login, user profile, user’s friends, user’s games,
chat with user, main comprehensive o

| črta                   | požadované body | zdôvodnenie, ak nie je zrejmé                                                                                        |
|------------------------|-----------------|----------------------------------------------------------------------------------------------------------------------|
| entity                 | 6               | users, sessions, applications, collections, play_sessions, friendships, chats, messages                              |
| okná                   | 9               | Login, Library (complex), Profile, Friends, Add/edit application, settings, chat (complex), friend profile (complex) |
| SQL                    | 4               | JdbcClient + PostgreSQL                                                                                              |
| NoSQL                  | 0               |                                                                                                                      |
| DAO                    | 2               |                                                                                                                      |
| Factory                | 1               | ApplicationLauncher                                                                                                  |
| REST DAO               | 2               |                                                                                                                      |
| unit testy             | 5               | + ChatService, FriendshipService, ApplicationService, FriendProfileService                                           |
| prispôsobivý layout    | 1               |                                                                                                                      |
| netradičná technológia | 2               | jjwt, lombok, spring validation                                                                                      |
| dizajn                 | 2               |                                                                                                                      |
| viacjazyčnosť          | 1               |                                                                                                                      |
| kreativita             | 2               | Multiplatformový launcher                                                                                            |
| spolu                  | 37              |                                                                                                                      |
