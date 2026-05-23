const { JSDOM } = require('jsdom');
const fs = require('fs');
const path = require('path');

// Polyfill CSSStyleSheet for jsdom
class CSSStyleSheet {
    constructor() { this.cssRules = []; }
    insertRule(rule, index) { this.cssRules.push(rule); return index; }
    deleteRule(index) { this.cssRules.splice(index, 1); }
}
global.CSSStyleSheet = CSSStyleSheet;

// Setup JSDOM with full browser-like environment
const dom = new JSDOM('<!DOCTYPE html><html><body><div id="mermaid"></div></body></html>', {
    url: 'http://localhost',
    referrer: 'http://localhost',
    contentType: 'text/html',
    includeNodeLocations: true,
    storageQuota: 10000000
});

// Set up globals that mermaid needs
global.window = dom.window;
global.document = dom.window.document;
global.navigator = dom.window.navigator;
global.XMLSerializer = dom.window.XMLSerializer;
global.Node = dom.window.Node;
global.Element = dom.window.Element;
global.HTMLElement = dom.window.HTMLElement;
global.SVGElement = dom.window.SVGElement;

// Mock getBBox for SVG elements
dom.window.SVGElement.prototype.getBBox = function() {
    return { x: 0, y: 0, width: 800, height: 600 };
};

// Mock getComputedStyle
dom.window.getComputedStyle = function() {
    return {
        getPropertyValue: () => ''
    };
};

// Now require mermaid
const mermaid = require('mermaid').default;

const erCode = `erDiagram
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

    User ||--o{ Post : publish
    User ||--o{ Comment : write
    User ||--o{ Review : review
    User ||--o{ BookshelfItem : shelve
    User ||--o{ ReadingHistory : history
    User ||--o{ ReadingSession : session
    User ||--o{ BookmarkNote : bookmark
    User ||--o{ Notification : receive
    User ||--o{ FavoriteItem : favorite
    User ||--o{ AiChatHistory : chat
    User ||--o{ Report : report
    User ||--o{ GroupPost : group_post
    User ||--o{ BookGroupMember : join_group
    User ||--o{ ChallengeParticipant : join_challenge
    User ||--o{ UserAchievement : unlock
    User ||--o{ BuddyRead : buddy_user1
    User ||--o{ BuddyRead : buddy_user2
    User ||--o{ Follow : follow
    User ||--o{ Follow : followed
    User ||--o{ ReadingChallenge : create_challenge

    Book ||--o{ Post : about
    Book ||--o{ Review : reviewed
    Book ||--o{ BookshelfItem : shelved
    Book ||--o{ ReadingSession : read
    Book ||--o{ BookmarkNote : bookmarked
    Book ||--o{ BuddyRead : buddy_read

    Post ||--o{ Comment : has
    Comment ||--o{ Comment : reply

    Achievement ||--o{ UserAchievement : unlocked

    BookGroup ||--o{ BookGroupMember : has_member
    BookGroup ||--o{ GroupPost : has_post

    ReadingChallenge ||--o{ ChallengeParticipant : has_participant`;

async function main() {
    console.log('Initializing mermaid...');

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
            diagramPadding: 20,
            layoutDirection: 'TB',
            entityPadding: 18,
            stroke: '#333',
            fill: '#fafafa',
            fontSize: 13
        }
    });

    console.log('Rendering diagram...');

    try {
        const { svg } = await mermaid.render('er-diagram', erCode);
        console.log('SVG generated, length:', svg.length);

        // Save SVG
        const svgPath = path.join(__dirname, '概念ER图.svg');
        fs.writeFileSync(svgPath, svg);
        console.log('SVG saved to:', svgPath);

        // Convert SVG to JPG using sharp - high density for readability
        console.log('Converting to JPG...');
        const sharp = require('sharp');
        await sharp(Buffer.from(svg), { density: 300 })
            .flatten({ background: '#ffffff' })
            .jpeg({ quality: 100 })
            .toFile(path.join(__dirname, '概念ER图.jpg'));
        console.log('JPG saved to: 概念ER图.jpg');

    } catch (e) {
        console.error('Render error:', e.message);
        console.error(e.stack);
    }
}

main();
