const zlib = require('zlib');
const https = require('https');
const fs = require('fs');
const path = require('path');

// Read the mermaid code from the HTML file or use the ER diagram directly
const mermaidCode = `erDiagram
    User {
        Long userId PK
        String username
        String account UK
        String passwordHash
        String avatarUrl
        String bio
        String tags
        String role
    }

    Book {
        Long bookId PK
        String title
        String author
        String coverUrl
        String description
        String category
        double rating
        int pageCount
        int readerCount
        String tags
    }

    Post {
        Long postId PK
        Long userId FK
        String authorName
        Long bookId FK
        String content
        String aiSummary
        int likes
        int comments
        String createdAt
    }

    Comment {
        Long commentId PK
        Long postId FK
        Long userId FK
        String authorName
        String content
        Long parentId FK
        String createdAt
        int likes
    }

    Review {
        Long reviewId PK
        Long userId FK
        Long bookId FK
        int rating
        String content
        String pros
        String cons
        String suitableFor
        datetime createdAt
    }

    Follow {
        Long followId PK
        Long followerId FK
        Long followingId FK
        String createdAt
    }

    BookshelfItem {
        Long itemId PK
        Long userId FK
        Long bookId FK
        String title
        String coverUrl
        int progress
        int currentPage
        String status
    }

    ReadingHistory {
        Long historyId PK
        Long userId FK
        String title
        String progress
    }

    ReadingSession {
        Long sessionId PK
        Long userId FK
        Long bookId FK
        String date
        int minutes
        int pagesRead
        String timePeriod
        String createdAt
    }

    BookmarkNote {
        Long bookmarkId PK
        Long userId FK
        Long bookId FK
        String bookTitle
        String content
        String note
        int page
        String type
        String createdAt
    }

    Notification {
        Long notificationId PK
        Long userId FK
        String type
        String content
        Long fromUserId FK
        String relatedType
        String createdAt
        boolean isRead
    }

    Achievement {
        Long achievementId PK
        String name
        String description
        String iconUrl
        String category
        int thresholdValue
        String thresholdUnit
    }

    UserAchievement {
        Long id PK
        Long userId FK
        Long achievementId FK
        String unlockedAt
    }

    BookGroup {
        Long groupId PK
        String name
        String description
        String coverUrl
        int memberCount
        String currentBook
        String status
        String memberIds
    }

    BookGroupMember {
        Long id PK
        Long groupId FK
        Long userId FK
    }

    GroupPost {
        Long groupPostId PK
        Long groupId FK
        Long userId FK
        String content
        String createdAt
    }

    ReadingChallenge {
        Long challengeId PK
        String title
        String description
        int targetBooks
        String startDate
        String endDate
        String category
        Long creatorId FK
        String participantIds
    }

    ChallengeParticipant {
        Long id PK
        Long challengeId FK
        Long userId FK
    }

    BuddyRead {
        Long buddyReadId PK
        Long bookId FK
        String bookTitle
        Long user1Id FK
        Long user2Id FK
        String status
        datetime createdAt
    }

    FavoriteItem {
        Long favoriteId PK
        Long userId FK
        String title
        String note
        String type
        Long sourceId FK
    }

    AiChatHistory {
        Long chatId PK
        Long userId FK
        String sessionId
        String messages
        String title
        String createdAt
        String updatedAt
    }

    Report {
        Long reportId PK
        Long reporterUserId FK
        String targetType
        Long targetId
        String reason
        String status
        String createdAt
    }

    SystemConfig {
        Long configId PK
        String configKey UK
        String configValue
        String description
    }

    User ||--o{ Post : "publish"
    User ||--o{ Comment : "write"
    User ||--o{ Review : "review"
    User ||--o{ BookshelfItem : "shelve"
    User ||--o{ ReadingHistory : "history"
    User ||--o{ ReadingSession : "session"
    User ||--o{ BookmarkNote : "bookmark"
    User ||--o{ Notification : "receive"
    User ||--o{ FavoriteItem : "favorite"
    User ||--o{ AiChatHistory : "chat"
    User ||--o{ Report : "report"
    User ||--o{ GroupPost : "post_in_group"
    User ||--o{ BookGroupMember : "join_group"
    User ||--o{ ChallengeParticipant : "join_challenge"
    User ||--o{ UserAchievement : "unlock"
    User ||--o{ BuddyRead : "buddy_read_as_user1"
    User ||--o{ BuddyRead : "buddy_read_as_user2"
    User ||--o{ Follow : "follow"
    User ||--o{ Follow : "followed"
    User ||--o{ ReadingChallenge : "create_challenge"

    Book ||--o{ Post : "about"
    Book ||--o{ Review : "reviewed"
    Book ||--o{ BookshelfItem : "shelved"
    Book ||--o{ ReadingSession : "read"
    Book ||--o{ BookmarkNote : "bookmarked"
    Book ||--o{ BuddyRead : "buddy_read"

    Post ||--o{ Comment : "has"
    Comment ||--o{ Comment : "reply"

    Achievement ||--o{ UserAchievement : "unlocked"

    BookGroup ||--o{ BookGroupMember : "has_member"
    BookGroup ||--o{ GroupPost : "has_post"

    ReadingChallenge ||--o{ ChallengeParticipant : "has_participant"`;

// Encode for mermaid.ink: base64url(zlib_deflate(code))
const compressed = zlib.deflateSync(Buffer.from(mermaidCode, 'utf-8'));
const base64url = compressed.toString('base64url');

console.log('Encoded length:', base64url.length);
console.log('Fetching from mermaid.ink...');

const url = `https://mermaid.ink/img/${base64url}?type=jpg&bgColor=white&width=2400`;

https.get(url, (res) => {
    if (res.statusCode >= 300 && res.statusCode < 400) {
        console.log('Redirect to:', res.headers.location);
        https.get(res.headers.location, (res2) => {
            const chunks = [];
            res2.on('data', c => chunks.push(c));
            res2.on('end', () => {
                const outputPath = path.join(__dirname, '概念ER图.jpg');
                fs.writeFileSync(outputPath, Buffer.concat(chunks));
                console.log('Saved to:', outputPath, `(${Buffer.concat(chunks).length} bytes)`);
            });
        });
        return;
    }
    if (res.statusCode !== 200) {
        console.log('HTTP', res.statusCode);
        return;
    }
    const chunks = [];
    res.on('data', c => chunks.push(c));
    res.on('end', () => {
        const outputPath = path.join(__dirname, '概念ER图.jpg');
        fs.writeFileSync(outputPath, Buffer.concat(chunks));
        console.log('Saved to:', outputPath, `(${Buffer.concat(chunks).length} bytes)`);
    });
}).on('error', (e) => {
    console.error('Error:', e.message);
    console.log('Trying fallback with local render...');
});
