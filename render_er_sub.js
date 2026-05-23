// Render 4 domain-specific ER sub-diagrams + 1 simplified overview
const { JSDOM } = require('jsdom');
const fs = require('fs');
const path = require('path');

// Polyfills
class CSSStyleSheet {
    constructor() { this.cssRules = []; }
    insertRule(rule, index) { this.cssRules.push(rule); return index; }
    deleteRule(index) { this.cssRules.splice(index, 1); }
}
global.CSSStyleSheet = CSSStyleSheet;

const dom = new JSDOM('<!DOCTYPE html><html><body><div id="mermaid"></div></body></html>', {
    url: 'http://localhost', contentType: 'text/html', storageQuota: 10000000
});
global.window = dom.window;
global.document = dom.window.document;
global.navigator = dom.window.navigator;
global.XMLSerializer = dom.window.XMLSerializer;
global.Node = dom.window.Node;
global.Element = dom.window.Element;
global.HTMLElement = dom.window.HTMLElement;
global.SVGElement = dom.window.SVGElement;
dom.window.SVGElement.prototype.getBBox = () => ({ x: 0, y: 0, width: 800, height: 600 });
dom.window.getComputedStyle = () => ({ getPropertyValue: () => '' });

const mermaid = require('mermaid').default;
const sharp = require('sharp');

// ---------- domain diagrams ----------

const diagrams = {
    "概念ER图_核心社交域": {
        title: "核心社交域 — User, Book, Post, Comment, Review, Follow, Notification",
        code: `erDiagram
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

    User ||--o{ Post : publish
    User ||--o{ Comment : write
    User ||--o{ Review : review
    User ||--o{ Follow : follower
    User ||--o{ Follow : following
    User ||--o{ Notification : receive
    User ||--o{ Notification : trigger

    Book ||--o{ Post : about
    Book ||--o{ Review : reviewed

    Post ||--o{ Comment : has
    Comment ||--o{ Comment : reply`
    },

    "概念ER图_阅读行为域": {
        title: "阅读行为域 — BookshelfItem, ReadingSession, ReadingHistory, BookmarkNote",
        code: `erDiagram
    User {
        Long userId PK
        String username
    }

    Book {
        Long bookId PK
        String title
        String author
        int pageCount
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

    ReadingHistory {
        Long historyId PK
        Long userId FK
        String title
        String progress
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

    User ||--o{ BookshelfItem : shelve
    User ||--o{ ReadingSession : read_session
    User ||--o{ ReadingHistory : read_history
    User ||--o{ BookmarkNote : bookmark

    Book ||--o{ BookshelfItem : shelved
    Book ||--o{ ReadingSession : read_in
    Book ||--o{ BookmarkNote : bookmarked`
    },

    "概念ER图_社区挑战域": {
        title: "社区挑战域 — BookGroup, GroupPost, ReadingChallenge, BuddyRead",
        code: `erDiagram
    User {
        Long userId PK
        String username
    }

    Book {
        Long bookId PK
        String title
        String author
    }

    BookGroup {
        Long groupId PK
        String name
        String description
        String coverUrl
        int memberCount
        String currentBook
        String status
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

    User ||--o{ BookGroupMember : join_group
    User ||--o{ GroupPost : post_in_group
    User ||--o{ ReadingChallenge : create_challenge
    User ||--o{ ChallengeParticipant : join_challenge
    User ||--o{ BuddyRead : invite
    User ||--o{ BuddyRead : accept

    BookGroup ||--o{ BookGroupMember : has_member
    BookGroup ||--o{ GroupPost : has_post

    ReadingChallenge ||--o{ ChallengeParticipant : has_participant

    Book ||--o{ BuddyRead : buddy_read`
    },

    "概念ER图_成就系统域": {
        title: "成就与辅助域 — Achievement, FavoriteItem, AiChatHistory, Report, SystemConfig",
        code: `erDiagram
    User {
        Long userId PK
        String username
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

    User ||--o{ UserAchievement : unlock
    User ||--o{ FavoriteItem : favorite
    User ||--o{ AiChatHistory : chat
    User ||--o{ Report : report

    Achievement ||--o{ UserAchievement : unlocked_by`
    }
};

const SvgToJpg = (svg, filename) =>
    sharp(Buffer.from(svg), { density: 300 })
        .flatten({ background: '#ffffff' })
        .jpeg({ quality: 100 })
        .toFile(filename);

async function main() {
    mermaid.initialize({
        startOnLoad: false,
        theme: 'neutral',
        themeVariables: {
            primaryColor: '#ffffff',
            primaryBorderColor: '#333333',
            primaryTextColor: '#222222',
            lineColor: '#555555',
            fontSize: '14px'
        },
        er: {
            diagramPadding: 40,
            layoutDirection: 'TB',
            entityPadding: 20,
            stroke: '#333',
            fill: '#fafafa',
            fontSize: 14
        }
    });

    for (const [name, diag] of Object.entries(diagrams)) {
        console.log(`Rendering: ${name}...`);
        try {
            const { svg } = await mermaid.render(`${name}-svg`, diag.code);
            const jpgPath = path.join(__dirname, `${name}.jpg`);
            await SvgToJpg(svg, jpgPath);
            console.log(`  -> ${name}.jpg saved (${fs.statSync(jpgPath).size} bytes)`);
        } catch (e) {
            console.error(`  -> Error: ${e.message}`);
        }
    }

    console.log('\nDone! All 4 domain diagrams generated.');
}

main();
