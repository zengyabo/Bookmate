# Design

## Theme

**Scene**: 大学生晚上10点在宿舍床上，暖光台灯下用手机阅读。不是冷冰冰的效率工具，而是一个有温度的阅读角落。

**Decision**: Light mode as primary (reading feels natural in light, like a book). Dark mode for night reading, warm-toned dark (not pure black, warm dark brown).

## Color

**Strategy**: Committed. A warm amber/terracotta accent carries ~40% of the UI. Not the "SaaS blue" reflex, not the "fitness coral" reflex. The secondary sage green balances warmth with calm, used for reading progress and positive states.

### Light scheme

| Token | Hex | Usage |
|---|---|---|
| primary | `#C56A3C` | Primary buttons, active tab, accent icons, AI badge |
| primaryContainer | `#F5E6D8` | Chips, tags, selected backgrounds, AI message bubbles |
| secondary | `#6B8E7B` | Secondary actions, reading progress, achievement icons |
| secondaryContainer | `#E4EFE8` | Secondary chips, reading challenge cards, progress bars |
| tertiary | `#8B5E75` | Highlights, bookmarks, special labels, AI sparkle icon |
| background | `#FAF7F2` | App background — warm paper |
| surface | `#FFFCF8` | Cards, dialogs, AI chat bubble (self) |
| surfaceVariant | `#F2EDE5` | Dividers, input fields, disabled states, AI chat bubble (other) |
| onSurface | `#2C2416` | Primary text |
| onSurfaceVariant | `#6B5E4E` | Secondary text, captions, timestamps |
| error | `#BA1A1A` | Errors |
| onError | `#FFFFFF` | On-error text |

### Dark scheme

| Token | Hex | Usage |
|---|---|---|
| primary | `#E8A87C` | Primary — lighter for dark bg contrast |
| primaryContainer | `#5C3A24` | Chips, tags |
| secondary | `#8CB89F` | Secondary |
| secondaryContainer | `#2E4036` | Secondary chips |
| tertiary | `#C49DB3` | Highlights |
| background | `#1E1B16` | App background — warm dark, not pure black |
| surface | `#282420` | Cards |
| surfaceVariant | `#3A3530` | Inputs, dividers |
| onSurface | `#F0EAE0` | Primary text |
| onSurfaceVariant | `#BFB8AC` | Secondary text |

### Reading surface

The reader itself uses a separate palette, independent of app chrome:
- Day (暖白): `#FDFBF7` bg, `#2C2416` text
- Sepia (羊皮纸): `#F4ECD8` bg, `#3D2E1A` text
- Night (夜间): `#1A1814` bg, `#D4C8B0` text
- Mint (薄荷): `#EAF4EE` bg, `#2E4036` text
- Custom: user-picked color

## Typography

### Font stack
- Chinese: System default (Noto Sans CJK / MIUI system font)
- English: User-toggleable between system default and system serif for book content
- Reading body: user-selectable between CN and EN font families
- Monospace: for reading stats and numbers

### Scale

| Role | Size | Weight | Line height | Use |
|---|---|---|---|---|
| headlineLarge | 28sp | Bold | 36sp | Screen titles |
| headlineMedium | 22sp | SemiBold | 28sp | Section headers |
| titleLarge | 20sp | Bold | 26sp | Book titles, card headings |
| titleMedium | 17sp | Medium | 22sp | Dialog titles, list headings |
| bodyLarge | 17sp | Normal | 28sp | Reading content, post body |
| bodyMedium | 15sp | Normal | 22sp | Feed text, descriptions |
| bodySmall | 13sp | Normal | 18sp | Captions, timestamps |
| labelLarge | 14sp | Medium | 20sp | Button text, tabs |
| labelMedium | 12sp | Medium | 16sp | Chips, badges |
| labelSmall | 11sp | Medium | 16sp | Overlines, category tags |

Reading body text defaults to 18sp with 30sp line height. User can adjust scale across 5 presets: 特小 (0.8x), 小 (0.9x), 标准 (1.0x), 大 (1.15x), 特大 (1.3x).

## Spacing

Base unit: 4dp

| Name | Value | Use |
|---|---|---|
| xs | 4dp | Icon-text gap, chip padding |
| sm | 8dp | Card inner padding, list gaps |
| md | 16dp | Screen padding, card gaps |
| lg | 24dp | Section spacing |
| xl | 32dp | Major section breaks |
| 2xl | 48dp | Hero spacing, empty states |

## Elevation

Flat and subtle. Shadow only for floating actions and dialogs. Cards use a 1dp hairline border in outlineVariant instead of elevation shadows. The `ModernCard` composable enforces this: `CardElevation` enum exists for API compatibility but all values resolve to 0dp.

## Component conventions

### Shared components (ModernComponents.kt)
- **ModernCard**: 16dp radius, 1dp outlineVariant border, 0dp elevation, surface fill. Supports optional click with no ripple indication. The standard card for all surfaces.
- **GradientButton**: Solid accent-color button, 12dp radius, 48dp min height. The `colors` list parameter accepts multiple entries for legacy callers but uses only the first.
- **TopBrand**: "Bookmate" wordmark in primary color, serif font, used as the consistent header brand element across screens.
- **EmptyState / LoadingState / ErrorState**: Standardized state components with icon, message, and optional action button.

### Cards
- 16dp radius, 1dp surfaceVariant border, no shadow. Use ModernCard.
- Book cover cards: 6dp radius, subtle inner shadow for depth. Use BookCoverComponents.

### Buttons
- 12dp radius, 48dp min height for touch targets
- Primary: accent fill, onPrimary text
- Secondary: outlineVariant border, surface fill

### Inputs
- 8dp radius, surfaceVariant fill, no outline unless focused
- Chat input: rounded pill shape, 24dp radius

### Tabs
- Underline indicator, 3dp height, no pill backgrounds
- Active tab: primary color text + indicator

### Chips
- 20dp radius, primaryContainer fill
- AssistChip for tags, FilterChip for categories

### Avatars
- Circle, 40dp for list items, 64dp for profile, 96dp for profile header
- Edit badge: 28dp circle, primary fill, overlaid at bottom-end

### Book covers
- 6dp radius, subtle inner shadow, aspect ratio ~2:3
- Cover placeholder: primaryContainer fill with title text

### AI chat
- Message bubbles: user messages use surface, AI messages use primaryContainer
- AI input: rounded pill, 24dp radius, with send button
- AI typing indicator: three animated dots in primaryContainer bubble
- Streamed text appears character-by-character or in chunks via SSE
- AI history: conversation list with truncated first-message preview
- Quick action chips below empty chat state for common prompts

### Charts & stats
- Bar charts for weekly/monthly reading time (ChartComponents.kt)
- Stat cards: icon + large number + unit + label in a row with vertical dividers
- Reading progress: horizontal bar with secondary fill, 8dp radius
- Achievement badges: 72dp circle, category-colored fill, icon center

### Lists & feeds
- Feed cards: ModernCard with author avatar, title, excerpt, book link, like/comment counts
- Comment tree: indented nested items, 16dp per level, author badge on own comments
- Shelf grid: 2-column book cover grid with progress overlay

## Motion

- Transitions: 200ms ease-out-quint
- Page transitions: 300ms shared element where applicable
- No bounce, no elastic. Nothing should feel cartoonish.
- Pull to refresh: simple indicator, no custom animation
- Reader page turn: horizontal slide, 250ms
- AI text streaming: SSE delta chunks, no artificial typewriter delay
- Tab switching: no animation, instant swap

## Icons

- Material Icons default set (outlined weight preferred)
- Weight: outlined for UI chrome, filled for active/selected states
- Size: 24dp default, 20dp in compact areas, 14dp in edit badges
- AI-related: `AutoAwesome` for AI features, sparkle accent on AI-branded elements
- Social: `Favorite` (like), `ChatBubble` (comment), `Share`, `PersonAdd` (follow)
- Reading: `AutoStories`, `Bookmark`, `MenuBook`, `HistoryEdu`
- Stats: `Schedule`, `Leaderboard`, `EmojiEvents`, `LocalFireDepartment`

## Empty states

Each major surface has a considered empty state, not just a blank screen:
- Shelf empty: illustration + "开始添加你的第一本书" + browse button
- AI chat empty: welcome message + quick action chips (推荐书单, 分析阅读DNA, 热门话题)
- Community empty: "还没有动态，去书架找本书开始阅读吧"
- Notifications empty: Inbox icon + "暂无通知"
- Bookmarks/notes empty: Bookmark icon + tab-specific message + "开始阅读" CTA

Never show a blank screen. Always give the user a clear next action.

## Reader-specific

The reader is the heart of the app. Its surface must feel like a physical page:

- Page content area: 40dp horizontal margin from screen edge
- Progress indicator: subtle top bar, auto-hides during reading
- Chapter title: small, muted, centered at top of each page
- Page number: small, muted, centered at bottom
- Font settings: 5 presets (特小 0.8x, 小 0.9x, 标准 1.0x, 大 1.15x, 特大 1.3x) + EN/CN font family toggle
- Background: 5 presets (暖白, 羊皮纸, 夜间, 薄荷, 自定义) in a horizontal chip row
- Auto-save: progress saved on each page turn and on reader close
