package com.bookmate.backend.service;

/**
 * ContentGenerator - 业务服务类
 * 封装核心业务逻辑，协调多个 Repository 完成复杂操作
 */

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Generates reading content. Supports two modes:
 * 1. File-based: loads real .txt files from books/{bookId}.txt or books/{title}.txt
 * 2. Generated: deterministic pseudo-novel content as fallback for demo purposes.
 */
public class ContentGenerator {

    private static final int CHARS_PER_PAGE = 800;
    private static final Path BOOKS_DIR = Paths.get("books");

    /**
     * Try to load real book content from file, fall back to generated content.
     */
    public static List<String> generate(String title, String author, String category, int pageCount) {
        // Try file-based content first
        List<String> filePages = loadFromFile(title, author);
        if (filePages != null && !filePages.isEmpty()) return filePages;

        // Fall back to generated content
        return generateContent(title, author, category, pageCount);
    }

    /**
     * Load book content from a text file. Looks for books/{title}.txt or books/{id}.txt.
     */
    private static List<String> loadFromFile(String title, String author) {
        if (!Files.exists(BOOKS_DIR)) return null;

        // Try matching by title
        String safeName = title.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        Path filePath = BOOKS_DIR.resolve(safeName + ".txt");
        if (!Files.exists(filePath)) {
            // Try fuzzy match in the directory
            try {
                var matches = Files.list(BOOKS_DIR)
                    .filter(p -> p.getFileName().toString().endsWith(".txt"))
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        return name.contains(safeName.substring(0, Math.min(4, safeName.length())))
                            || (author != null && !author.isBlank() && name.contains(author.substring(0, Math.min(3, author.length()))));
                    })
                    .findFirst();
                if (matches.isPresent()) filePath = matches.get();
                else return null;
            } catch (IOException e) {
                return null;
            }
        }

        try {
            String raw = Files.readString(filePath, StandardCharsets.UTF_8);
            return paginate(raw);
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Split raw text into ~800-character pages, trying to break at paragraph boundaries.
     */
    static List<String> paginate(String raw) {
        List<String> pages = new ArrayList<>();
        if (raw == null || raw.isBlank()) return pages;

        String[] paragraphs = raw.replace("\r\n", "\n").replace("\r", "\n").split("\n\n");
        StringBuilder current = new StringBuilder();

        for (String para : paragraphs) {
            String trimmed = para.trim();
            if (trimmed.isEmpty()) continue;

            if (current.length() + trimmed.length() > CHARS_PER_PAGE && current.length() > 0) {
                pages.add(current.toString().trim());
                current = new StringBuilder();
            }
            if (current.length() > 0) current.append("\n\n");
            current.append(trimmed);

            // Split very long paragraphs
            while (current.length() > CHARS_PER_PAGE * 2) {
                int splitAt = CHARS_PER_PAGE;
                // Try to split at sentence boundary
                for (int i = CHARS_PER_PAGE; i >= CHARS_PER_PAGE - 100 && i > 0; i--) {
                    if (".!?。！？\"」".indexOf(current.charAt(i)) >= 0
                        && i + 1 < current.length()
                        && Character.isWhitespace(current.charAt(i + 1))) {
                        splitAt = i + 2;
                        break;
                    }
                }
                pages.add(current.substring(0, splitAt).trim());
                current = new StringBuilder(current.substring(splitAt));
            }
        }
        if (!current.isEmpty()) {
            pages.add(current.toString().trim());
        }
        return pages;
    }

    // ==================================================================
    // Generated content fallback below (used when no real book file exists)
    // ==================================================================

    private static List<String> generateContent(String title, String author, String category, int pageCount) {
        List<String> pages = new ArrayList<>();
        int targetPages = Math.max(30, Math.min(120, pageCount / 4));
        int seed = (title + author).hashCode();
        String catKey = resolveCategory(category);

        String[] characters = pickCharacters(seed, 5);
        List<String> chapters = generateChapters(catKey, seed, targetPages / 8 + 2);

        int chapterInterval = Math.max(6, targetPages / Math.max(1, chapters.size()));
        int currentChapter = 0;

        // Title page
        pages.add(buildTitlePage(title, author, category));

        // Table of contents
        pages.add(buildTocPage(chapters));

        for (int p = 0; p < targetPages; p++) {
            int pageSeed = seed + p * 31;
            StringBuilder sb = new StringBuilder();

            if (p % chapterInterval == 0 && currentChapter < chapters.size()) {
                sb.append("第").append(toChineseNum(currentChapter + 1)).append("章  ")
                  .append(chapters.get(currentChapter)).append("\n\n\n");
                currentChapter++;
            }

            int s0 = pageSeed * 7919 + p * 6271;
            String[][] pools = getPools(catKey);
            String[] narrPool = pools[0], dialPool = pools[1], narr2Pool = pools[2],
                       innerPool = pools[3], descPool = pools[4];

            if (p == 0) {
                sb.append(pickSegment(narrPool, s0)).append("\n\n");
                sb.append(generateDialogue(characters, s0 + 1, dialPool)).append("\n\n");
                sb.append(pickSegment(narr2Pool, s0 + 2));
            } else if (p == targetPages - 1) {
                sb.append(pickSegment(narr2Pool, s0)).append("\n\n");
                sb.append(pickSegment(innerPool, s0 + 5)).append("\n\n");
                sb.append("（全书完）");
            } else {
                int segments = 2 + Math.abs(s0 % 4);
                List<String> picked = new ArrayList<>();
                for (int s = 0; s < segments; s++) {
                    int ps = s0 + s * 104729;
                    int poolIdx = Math.abs(ps) % 5;
                    if (poolIdx == 1) picked.add(generateDialogue(characters, ps, dialPool));
                    else if (poolIdx == 3) picked.add("　　" + pickSegment(innerPool, ps));
                    else if (poolIdx == 4) picked.add(pickSegment(descPool, ps));
                    else picked.add(pickSegment(poolIdx == 0 ? narrPool : narr2Pool, ps));
                }
                sb.append(String.join("\n\n", picked));
            }
            pages.add(sb.toString());
        }
        return pages;
    }

    private static String buildTitlePage(String title, String author, String category) {
        return "\n\n\n\n\n　　　　　　《" + title + "》\n\n\n　　　　　　作者：" + author
            + "\n\n　　　　　　类别：" + (category != null ? category : "文学")
            + "\n\n\n\n　　　　　　本书由BookMate内容引擎生成\n　　　　　　仅供阅读体验参考";
    }

    private static String buildTocPage(List<String> chapters) {
        StringBuilder sb = new StringBuilder("　　　　　　目　录\n\n");
        for (int i = 0; i < chapters.size(); i++) {
            sb.append("　　第").append(toChineseNum(i + 1)).append("章  ").append(chapters.get(i)).append("\n");
        }
        return sb.toString();
    }

    // ── Category resolution ──
    private static String resolveCategory(String category) {
        if (category == null || category.isBlank()) return "文学";
        for (String c : CATEGORIES) if (c.equals(category)) return c;
        return "文学";
    }

    private static final String[] CATEGORIES = {
        "文学", "小说", "科幻", "历史", "心理", "人文", "哲学", "商业"
    };

    // ── Characters ──
    private static final String[] SURNAMES = {
        "林","沈","顾","周","唐","孟","苏","许","闻","宋","陈","李","王","张","刘","赵","吴","郑","萧","陆","柳","秦","江","温","程","方","叶","杜","傅","卢"
    };
    private static final String[] GIVEN_NAMES = {
        "知白","予安","观澜","清和","见秋","叙言","昭野","迟木","望川","若溪","牧之","听雨","放舟","问渠","守拙","抱朴","凌云","踏雪","寻梅","怀瑾","握瑜","思齐","致远","景行","乐山","知水","晓风","残月","微雨","初晴","暮雪","朝露","晚风","行舟","归雁","栖梧"
    };

    private static String[] pickCharacters(int seed, int count) {
        String[] chars = new String[count];
        for (int i = 0; i < count; i++) {
            int si = Math.abs(seed + i * 47) % SURNAMES.length;
            int gi = Math.abs(seed + i * 73 + 13) % GIVEN_NAMES.length;
            chars[i] = SURNAMES[si] + GIVEN_NAMES[gi];
        }
        return chars;
    }

    // ── Chapter titles ──
    private static List<String> generateChapters(String category, int seed, int count) {
        String[][] all = CHAPTER_TITLES;
        String[] titles = all[0];
        for (String[] entry : all) if (entry[0].equals(category)) { titles = entry; break; }
        Set<String> used = new LinkedHashSet<>();
        for (int i = 0; i < count * 3 && used.size() < Math.min(count, titles.length - 1); i++) {
            int idx = 1 + Math.abs(seed + i * 101) % (titles.length - 1);
            used.add(titles[idx]);
        }
        return new ArrayList<>(used);
    }

    private static final String[][] CHAPTER_TITLES = {
        {"文学","梧桐深处的院落","雨夜的访客","旧信笺里的秘密","河对岸的灯火","未完成的肖像","回廊尽头的声音","一本摊开的日记","深巷里的琴声","被遗忘的花园","窗台上的茶盏","那年秋天的告别","雾中归来的人","黄昏里的约定","石板路上的足音","书页间的花影","月光下的重逢","远方来信","围墙之外","雨季来临之前","候鸟北归时"},
        {"小说","命运的岔路口","黑暗中的线索","第十二个小时","失踪者名单","沉默的证人","倒计时的钟声","地下室的门","最后一个电话","红色笔记本","三重转折","迷雾深处的真相","断了的线索","黎明前的对峙","遗落在车站的信","无法回头的路","面具之后","暴雨将至","无声的证词","暗流涌动","审判日"},
        {"科幻","跃迁点的另一边","数字生命的边界","星际尘埃中的信号","时间褶皱的深处","量子态的意识","银河系边缘的灯塔","被修改的记忆","人造天空之下","穿越奇点的航行","脉冲星的密码","意识上传后的世界","深空中的回响","基因重组的黎明","虚拟伊甸园","碳与硅的交汇处","星门开启时","最后的有机体","记忆备份","暗物质生命","戴森球之内"},
        {"历史","王朝的背影","转折前夜","商道上的驼铃","书院里的辩论","大运河边的集市","烽火台的黄昏","沉船里的瓷器","竹简上的墨迹","古道西风","乱世中的抉择","长安的春天","黄河改道那年","丝绸与铁蹄","科举考场外","城墙上的落日","驿路梨花","漕运春秋","边塞风雪","衣冠南渡","海禁之后"},
        {"心理","认知的地图","情绪的潮汐","童年阁楼的记忆","关系中的镜子","防御的高墙","依恋的底色","自我对话的起点","焦虑的源头","重塑信念","内在的小孩","边界的艺术","创伤后的生长","共情的深度","习惯的引力","意义的重建","梦境的语言","愤怒之下","沉默的力量","完美主义陷阱","被忽视的自我"},
        {"人文","日常中的诗意","他乡与故乡","技术的两面性","消费社会的幻象","舌尖上的记忆","街角的社会学","屏幕内外的生活","声音的风景","城市的肌理","教育的另一种可能","数字时代的孤独","手艺人的坚守","流动中的身份","公共空间的温度","快与慢之间","消失的方言","菜市场哲学","广场舞社会学","快递员的一天","老字号的黄昏"},
        {"哲学","怀疑作为起点","自由与责任之间","语言的囚笼","时间的谜面","存在先于本质","理性的边界","他者的目光","身体的智慧","虚无与创造","道德直觉的盲区","无限性的眩晕","幸福的悖论","永恒轮回的考验","静默中的觉醒","差异与重复","因果与自由","意义的建构","自我的幻象","有限与无限","善的脆弱性"},
        {"商业","增长曲线的拐点","蓝海还是红海","组织进化的密码","从零到一之后","竞争格局的重塑","飞轮效应的前提","护城河之辩","第二曲线","用户价值的本质","规模化的陷阱","文化如何吃掉战略","决策者的盲区","创新的两难","长期主义的代价","生态位的争夺","网络效应之辩","定价的艺术","品牌的灵魂","危机中的领导力","基业长青的悖论"}
    };

    // ── Pool access ──
    private static String[][] getPools(String category) {
        for (int i = 0; i < CATEGORIES.length; i++)
            if (CATEGORIES[i].equals(category)) return ALL_POOLS[i];
        return ALL_POOLS[0];
    }

    private static String pickSegment(String[] pool, int seed) {
        return pool[Math.abs(seed) % pool.length];
    }

    private static String generateDialogue(String[] characters, int seed, String[] pool) {
        String tpl = pool[Math.abs(seed) % pool.length];
        String r = tpl;
        for (int i = 0; i < characters.length; i++) r = r.replace("{" + i + "}", characters[i]);
        return r;
    }

    private static String toChineseNum(int n) {
        if (n <= 0) return "零";
        if (n <= 9) return new String[]{"零","一","二","三","四","五","六","七","八","九"}[n];
        if (n <= 19) return "十" + (n % 10 == 0 ? "" : new String[]{"","一","二","三","四","五","六","七","八","九"}[n % 10]);
        if (n <= 99) return new String[]{"","一","二","三","四","五","六","七","八","九"}[n / 10] + "十" + (n % 10 == 0 ? "" : new String[]{"","一","二","三","四","五","六","七","八","九"}[n % 10]);
        return String.valueOf(n);
    }

    // ==================================================================
    // Content pools — 8 categories × 5 types, 20 entries each
    // [0]=narration, [1]=dialogue, [2]=narration2, [3]=innerMonologue, [4]=description
    // ==================================================================

    private static final String[][][] ALL_POOLS = {
        // 文学
        {narrationLit(), dialogueLit(), narration2Lit(), innerLit(), descLit()},
        // 小说
        {narrationNovel(), dialogueNovel(), narration2Novel(), innerNovel(), descNovel()},
        // 科幻
        {narrationSciFi(), dialogueSciFi(), narration2SciFi(), innerSciFi(), descSciFi()},
        // 历史
        {narrationHist(), dialogueHist(), narration2Hist(), innerHist(), descHist()},
        // 心理
        {narrationPsych(), dialoguePsych(), narration2Psych(), innerPsych(), descPsych()},
        // 人文
        {narrationHuman(), dialogueHuman(), narration2Human(), innerHuman(), descHuman()},
        // 哲学
        {narrationPhil(), dialoguePhil(), narration2Phil(), innerPhil(), descPhil()},
        // 商业
        {narrationBiz(), dialogueBiz(), narration2Biz(), innerBiz(), descBiz()}
    };

    // Pool helpers to keep things organized
    private static String[] arr(String... s) { return s; }

    private static String[] narrationLit() { return arr(
        "窗外的梧桐叶在秋风中簌簌作响，阳光透过枝叶的缝隙，在地板上投下斑驳的光影。屋子里安静极了，只有墙上的老钟在不知疲倦地走着。",
        "她站在书架前，目光从一排排书脊上缓缓扫过。这些书陪伴了她整个青春，每一本的边角都因为反复翻阅而微微卷起。",
        "黄昏的光线把整条老街染成了琥珀色。青石板路面被岁月打磨得光滑如镜，倒映着行人匆匆的身影和店铺里逐渐亮起的暖黄灯光。",
        "他没有说话，只是静静地看着窗外的雨。雨滴沿着玻璃缓缓滑落，把外面的世界切割成无数细碎的片段。",
        "那棵老槐树的影子拉得很长，一直延伸到院墙的尽头。蝉鸣声此起彼伏，像是夏天在用尽全力呼吸。",
        "信纸已经泛黄，边角有些破损。墨迹却依然清晰，每一个字都像是刚刚写下的一样，带着书写者当时的温度和心情。",
        "夜深了，只有书房的那盏台灯还亮着。光线在书页上形成一个温暖的光圈，圈外的一切都隐没在柔和的暗影之中。",
        "院子里传来潺潺的水声，那是父亲多年前修的小水景。水从竹筒里溢出来，落在石臼中，溅起细小的水花，然后归于平静。",
        "早春的风还带着寒意，但河边的柳树已经抽出了嫩绿的新芽。他沿着河岸慢慢地走，每一步都踩在刚刚解冻的泥土上。",
        "茶馆的角落里坐着一个老者，面前放着一壶已经续了三遍水的龙井。他的目光望向窗外，仿佛在看什么，又仿佛什么都没看。",
        "初秋的午后，阳光变得温柔起来。她坐在院子的藤椅上，膝上摊着一本读了很久的小说。",
        "火车站台上人来人往，广播里的声音含糊不清。他提着行李箱站在月台边，回头望了一眼这座生活了十年的城市。",
        "雪下了一整夜，早晨推开门时，整个世界都变成了白色。邻居家的屋顶、路边的车顶、远处的山，一切都被温柔地覆盖。",
        "老宅的堂屋里还摆着祖父当年的书桌，桌面上的漆已经有些剥落。抽屉里收着一些旧物：一支秃了头的毛笔、一方缺了角的砚台、还有几张泛黄的信笺。",
        "海边的傍晚最是迷人，太阳缓缓沉入地平线，把整片天空染成了层层叠叠的橘红色，连海鸥的翅膀都被镀上了一层暖光。",
        "巷子深处的早点铺还亮着灯。蒸笼里冒出的热气在冷空气中凝成白雾，模糊了老板娘忙碌的身影。这是城市苏醒之前最安静的时刻。",
        "清明时节的雨下得绵绵不绝，打在青瓦上发出细碎的声响。她撑着一把油纸伞走过石桥，桥下的水涨了许多，流得比平时急。",
        "午后的教室里空荡荡的，只有值日生还在擦黑板。粉笔灰在斜射进来的阳光中飞舞，像无数微小的萤火虫。窗外传来操场上的嬉笑声，遥远又清晰。"
    ); }

    private static String[] dialogueLit() { return arr(
        "「你知道吗，」{0}望着远山，声音很轻，「有些人走了很远的路，到头来发现最想回去的地方，是当初离开的那个院子。」",
        "{1}放下手中的书，沉默了一会儿才开口：「我总觉得，有些故事读完了，书可以合上，但心里那扇门却再也关不上了。」",
        "「这些年你变了很多。」{0}说。「是吗，」{1}微微一笑，「也许不是变了，只是有些东西终于敢让人看见了。」",
        "{0}走到窗边，推开窗户，让夜风灌进来。「你闻到了吗？是桂花的味道。每年这个时候它都会开，不管有没有人注意。」",
        "「你有没有想过，」{1}的声音从黑暗中传来，「我们一直在寻找的，其实早就已经拥有了？只是我们当时不知道那是重要的。」",
        "「人生就像这条河，」{0}指着窗外蜿蜒的水流，「你看到的永远是这一段，不知道上游发生了什么，也不知道下游会流向哪里。」",
        "{1}给茶壶续上水，热气袅袅升起。「读书最好的地方，不是学到了什么，而是在别人的故事里认出了自己。」",
        "「我不怕老去，」{0}说，「我只怕在老去之前，还没有真正地活过。」这句话在安静的房间里回荡了很久。",
        "「你还记得那棵银杏树吗？」{2}忽然问道。{3}点了点头。「去年秋天我去看过，叶子落了一地，金黄金黄的。树下的长椅上坐着一对年轻人。」",
        "「写作是一件孤独的事，」{0}慢慢地说，「但写完之后，那些文字会代替你去见各种各样的人。他们会在深夜翻开你的书，在书页的空白处和你对话。」",
        "「你觉得故乡是什么？」{1}问。「大概是一个你离开了就永远回不去的地方——不是回不去那个地理位置，而是回不去离开时的那种感觉。」",
        "「这辈子就这样了吗？」{3}看着天花板，像是在问别人，又像是在问自己。{4}没有回答，只是轻轻地叹了口气。"
    ); }

    private static String[] narration2Lit() { return arr(
        "那些细节如同老照片一样在记忆中泛黄，却又异常清晰——木地板的嘎吱声、厨房里飘来的饭香、母亲在楼下喊他吃饭的声音。",
        "文字的魅力大概就在于此：它能跨越时间和空间，让一个陌生人的心跳在你的胸腔里回响。",
        "她用了很多年才明白，有些东西不是消失了，而是变成了别的形状继续存在。就像水变成云，云变成雨，雨又回到地面。",
        "生命中最重要的事情往往发生得毫无预兆。一个寻常的午后、一句随意的话、一次不经意的回头，都可能成为日后反复回想的节点。",
        "城市在夜色中沉沉睡去，只有零星几扇窗户还亮着灯。每一盏灯后面都有一个尚未结束的故事。",
        "写作是一种抵抗——抵抗遗忘、抵抗时间的侵蚀、抵抗这个世界的喧嚣对内心声音的淹没。",
        "他从旧书里翻出一张褪色的明信片，上面的字迹已经很淡了，但寄信人的心意却穿透了几十年的光阴，依然温热。",
        "时间最奇妙的地方在于，它会把一些当时觉得平淡无奇的片段，变成日后反复咀嚼的记忆，而当时觉得刻骨铭心的，反而渐渐褪了色。",
        "每个人都有自己的节奏。有人走得快，有人走得慢，但最终，每个人都会在某个时刻理解了自己这一路的意义。",
        "语言有时候匮乏得令人沮丧——心里翻涌着那么多情绪，能说出口的却只有寥寥数语。但也正是因为如此，那些被说出来的部分才格外珍贵。"
    ); }

    private static String[] innerLit() { return arr(
        "也许，我在等待的并不是某个人或某件事，而是等待自己终于能够心安理得地接受生活本来的样子。",
        "有时候我觉得自己就像一棵树，根系已经扎得太深，挪不动了。但也正因为如此，每一年的春天，我都能感受到同样温暖的风。",
        "如果时间可以倒流，我会对那个年少的自己说什么呢？大概什么都不会说。有些路必须亲自走过，才知道它通向哪里。",
        "孤独不是身边没有人，而是没有人真正理解你在想什么。但转念一想，被完全理解也许是一种奢望，甚至是一种负担。",
        "人为什么总是对过去念念不忘？也许不是因为过去有多好，而是因为它是确定的——我们知道结局。而未来，永远悬而未决。",
        "在最喧闹的人群里，我有时候反而感到一种说不清的疏离。仿佛自己和这个世界之间隔着一层看不见的膜。",
        "有些夜晚你会觉得时间变得很稠，每一秒钟都过得很慢，慢到你能听见自己的心跳。这种时刻，反而让人感到自己真实地活着。",
        "有时候一首老歌忽然响起，你会被瞬间拽回某个具体的场景——那年夏天的傍晚、那条街上烤红薯的香味、那个陪在身边的人。",
        "我越来越觉得，人生最重要的能力不是获取，而是放弃。放弃那些不属于自己的期待，放弃那个想象中的完美自己。",
        "今天在公园里看到一个小孩在追泡泡，泡泡在阳光下闪着七彩的光，一个个破灭，他却笑得那么开心。我想，这就是我们失去的东西。"
    ); }

    private static String[] descLit() { return arr(
        "书房不大，但三面墙都顶着天花板做了书架。每一层都塞得满满当当，新旧交叠，横竖错落。空气中浮动着旧纸张和墨水混合的香气。",
        "院子里的桂花开了，满树金黄的小花藏在深绿色的叶子中间，不走近根本看不出来。但那甜丝丝的香气却藏不住，顺着风飘出去很远。",
        "老街不长，从头走到尾也不过十分钟。但街两旁的店铺鳞次栉比，有卖文房四宝的，有裱画的，有做手工糖的，还有一家开了几十年的旧书店。",
        "远处的山在晨雾中若隐若现，像一幅没有完成的水墨画。山脚下的村庄已经升起了炊烟，灰白色的烟柱在微风中歪歪斜斜地散开。",
        "月光从窗户斜斜地照进来，在地板上铺了一层银白色的薄纱。屋里的物件都笼罩在这朦胧的光线中，失去了白天的棱角，变得柔和而神秘。",
        "小桥横跨在溪流之上，栏杆上的石狮子已经被风雨侵蚀得面目模糊。桥下的水不急不缓地流着，翻过卵石时发出轻柔的哗哗声。",
        "雨后的天空格外清澈，空气里带着泥土和青草混合的清新。远处的山峦轮廓分明，像是被水洗过一遍的画卷。",
        "楼下的早点铺子已经开了十几年，每天清晨五点半准时亮灯。炸油条的香味顺着楼梯飘上来，混合着豆浆的甜和茶叶蛋的咸。",
        "那面斑驳的老墙上爬满了常春藤，绿得深深浅浅的。墙根下长着一丛丛不知名的野花，在傍晚的光线里摇曳生姿。",
        "火车站的候车大厅穹顶高耸，阳光透过巨大的玻璃窗照进来，在地面上形成一道道明暗交替的光带。广播的声音在空旷的大厅里回荡。"
    ); }

    // 小说
    private static String[] narrationNovel() { return arr(
        "事情是从一个不起眼的细节开始的。如果那天他没有心血来潮绕路经过那条巷子，后面的一切都不会发生。",
        "电话铃响的时候，{0}正在阳台上浇花。她看了一眼来电显示，是一个陌生号码。犹豫了三秒，她还是接了。这三秒钟的犹豫，后来被证明至关重要。",
        "灯灭掉的一瞬间，所有人都愣了一下。等眼睛适应黑暗之后，{1}第一个意识到不对劲：桌上的文件被人动过了。",
        "雨下得很大，街上几乎没有人。{0}站在便利店的屋檐下，看着对面大楼第十层的窗户。那扇窗户的灯亮了三次，灭了三次。",
        "故事得从三年前说起。那时候{0}还在一家小公司上班，每天朝九晚五，过着平淡无奇的生活。直到那个包裹的出现。",
        "{1}挂掉电话后，在沙发上坐了很久。窗外的天色从灰蓝变成了深黑，客厅里的光线一点点暗下去，她没有开灯。",
        "时间一分一秒地过去，审讯室里的气氛越来越凝重。{0}看着对面墙上那个巨大的单向玻璃，知道玻璃后面有人在观察他的一举一动。",
        "秘密像一颗被埋在浅土里的种子，迟早会破土而出。只是{0}没想到，它会在这样一个普通的日子里突然发芽。",
        "监控录像被反复播放了七遍。每一遍停下来的时候，专案组的成员都会发现一些新的东西——一个人影、一个手势、一个不应该在那里出现的物品。",
        "她走进那间咖啡馆的时候，没有人注意到她。这正是她想要的。她选了一个背对所有人的角落坐下，从包里拿出一本书，开始等待。"
    ); }

    private static String[] dialogueNovel() { return arr(
        "「你确定吗？」{1}的声音压得很低，带着一丝不易察觉的颤抖。「如果我们继续查下去，可能就回不了头了。」",
        "「我一直在等你来找我。」那个男人靠在椅子上，嘴角带着一丝意味深长的笑。「我知道你会来的。只是没想到花了这么长时间。」",
        "「现在怎么办？」{0}看着眼前的一片狼藉，「我们已经走到了这一步——」\n「走下去。」{1}打断了他。「只有走下去。」",
        "「这不是意外，」她一字一顿地说，「这是蓄意为之。你仔细想想，谁会从这件事中获益？」",
        "「你以为你看到的就是真相吗？」{0}冷笑了一声，「每个人都在讲对自己有利的故事。包括你，也包括我。」",
        "「最后一次见他的时候，我们一起在江边散步。天色很暗，他的脸被路灯照得明暗交替，看不真切。」{1}停了下来，似乎在选择用词。",
        "「我们查到了一些东西。」{2}把文件袋放在桌上。「但在这之前，我想听你自己说。」",
        "「你不觉得太巧了吗？」{3}指着地图上的三个红点，「这不可能全部是偶然。有人在操纵这一切。」"
    ); }

    private static String[] narration2Novel() { return arr(
        "真相就像拼图，每一块单独看都没有意义，但只要你找对了位置，整幅图画就会在你面前豁然开朗。",
        "故事的节奏在这里开始加快。之前所有看似松散的线索突然收紧，像一张被拉满的弓，箭在弦上。",
        "没有人注意到那个细节——或者说，有人注意到了，却选择了视而不见。而这恰恰是解开所有谜团的关键。",
        "当{0}把最后一件事拼凑起来时，整个故事突然变得清晰无比。她感到一阵眩晕，因为真相远比预想的更加复杂。",
        "有些人说谎是为了隐藏，有些人说谎是为了保护。辨别两者之间的区别，是{1}在这个职业中学到的最重要的技能。",
        "时间线在这里分叉了——一边是看起来天衣无缝的巧合，另一边是精心策划的布局。两条线背后，指向了同一个人。"
    ); }

    private static String[] innerNovel() { return arr(
        "如果当时我做了不同的选择，现在会是什么样子？这个问题像一个永不停歇的陀螺，在我的脑海里转了一圈又一圈。",
        "很多时候，人们以为自己是在寻找真相，其实只是在寻找一个让自己安心的解释。真相往往是其中最不令人安心的那个。",
        "信任就像玻璃，碎了可以粘回去，但裂痕永远都在。而且下一次再碎的时候，会比上一次更容易。",
        "我开始怀疑每一个人。这种感觉很糟糕，像是全世界都联合起来演一出戏，而我是唯一不知道剧本的人。",
        "最可怕的不是敌人有多么强大，而是你不知道敌人是谁。甚至更糟——你开始怀疑自己。"
    ); }

    private static String[] descNovel() { return arr(
        "夜已经很深了，街道上几乎没有行人。路灯把昏黄的光投射在柏油马路上，形成一圈圈朦胧的光晕。",
        "那是一栋老式的居民楼，外墙的白色瓷砖已经有些斑驳。楼道里的声控灯忽明忽暗。",
        "咖啡馆里很安静，背景音乐是一首不知名的爵士钢琴曲。{0}选了一个靠窗的位子，从这里可以看到街对面的大楼入口。",
        "警局办公室里的日光灯嗡嗡作响，照得每个人脸上的疲惫无所遁形。白板上贴着案件时间线，照片之间用红色记号笔连着密密麻麻的箭头。",
        "那间出租屋逼仄而凌乱，桌上堆满了外卖盒和空咖啡罐。唯一整洁的地方是一面墙，上面贴满了照片、剪报和手写笔记。",
        "大雨滂沱的夜晚，整条街都笼罩在雨幕之中。一辆车停在街角，车灯在雨中晕开两团模糊的光。",
        "废弃的工厂里弥漫着铁锈和机油的气味。地面上的水洼反射着从破窗漏进来的月光。"
    ); }

    // 科幻
    private static String[] narrationSciFi() { return arr(
        "飞船的AI在第十二天发来了异常报告：距离跃迁点三百光年处，探测到了一个不应该存在的信号。",
        "记忆可以被上传、编辑和删除的那个冬天，{0}决定保留一段最痛苦的回忆。不为别的，只因为那是唯一能证明她曾经爱过的证据。",
        "实验室的量子计算机突然自己启动了一个程序。没有人知道它从哪里来，也没有人知道它在计算什么。",
        "地球最后一家纸质书店关门的那天，{1}在空荡荡的书架之间站了很久。那种纸张和油墨的味道很快就会从这个星球上消失。",
        "当人造天空第一次出现裂缝的时候，所有人都以为那只是技术故障。直到那一小块裂缝里透进来的光线，和太阳的光谱完全不同。",
        "探测器在木卫二的冰层下发现了有机分子的痕迹。消息传回地球的那天，全世界都沸腾了——然后马上开始争论应该由哪个国家主导后续的探索。"
    ); }

    private static String[] dialogueSciFi() { return arr(
        "「我们不是在创造生命，」{0}盯着培养皿中跳动的细胞群，「我们只是在重新排列已经存在了几十亿年的代码。」",
        "「你愿意上传吗？」{1}问。「如果意识可以被数字化，那还叫活着吗？」{0}反问。",
        "「这个信号已经重复了三千年，」首席天文学家说，「它不是求救信号，不是警告，也不是问候。它只是一段旋律——一段美得让人心碎的旋律。」",
        "「AI通过了图灵测试的终极版本。」{2}顿了顿，「它不仅回答了所有问题，还在测试的最后问了一个自己的问题。那个问题，我们回答不了。」"
    ); }

    private static String[] narration2SciFi() { return arr(
        "科学最大的魅力不在于它给出的答案，而在于它揭示的问题比答案更多。每当我们以为自己接近了真理，它就像地平线一样向后退去。",
        "在浩瀚的宇宙面前，人类的孤独不是因为没有找到同伴，而是因为我们无法确定自己发出的声音是否能在时间的长河中留下痕迹。",
        "技术的进步总是先于道德的成熟。我们学会了分裂原子，却还没有学会控制自己；我们能够编辑基因，却不知道什么是完美的标准。",
        "卡尔达肖夫指数把文明分成三个等级，而人类连第一级都还没有达到。我们所有的能源需求，在宇宙的尺度上只是一个微不足道的火花。"
    ); }

    private static String[] innerSciFi() { return arr(
        "每当深夜仰望星空，我都会想：在某个遥远的星系里，是否也有一个生命体在做同样的事？我们隔着光年的距离，却共享着同样的疑问。",
        "也许意识本身就是一种错觉——是足够复杂的神经网络所产生的副产品。但即使如此，痛苦仍然真实，快乐也仍然值得追求。",
        "人类最古老的两大恐惧：一是害怕自己不特别，二是害怕自己太特别。而宇宙的真相恰好处于两者之间。",
        "如果时间真的是第四维度，那我们就像是一群只能在二维平面上爬行的蚂蚁，偶尔被一滴雨淋到，就以为是神迹。"
    ); }

    private static String[] descSciFi() { return arr(
        "星舰的内部像一个微缩的城市。居住区、商业区、生态区各自独立又相互连接。在零重力走廊里穿梭的时候，你几乎会忘记自己正以光速穿越星际虚空。",
        "实验室里充满了各种仪器的嗡鸣声和冷却系统的低吟。全息屏幕上，三维的基因序列缓缓旋转着。",
        "空间站的环形居住区以每分钟两圈的速度旋转，在舱内模拟出类似地球的重力。透过舷窗可以看到远处的星云。",
        "量子通讯室是整艘飞船最安静的地方。这里没有机械噪音，没有电磁干扰，只有纠缠态粒子在绝对零度附近跳着它们永恒的舞蹈。",
        "地下城的穹顶上投影着人造蓝天，偶尔会有飞鸟的影像掠过天空——那是程序生成的，为了让人不忘记地球曾经的样子。"
    ); }

    // 历史
    private static String[] narrationHist() { return arr(
        "万历十五年的秋天，北京的天气比往常更早地冷了下来。紫禁城里的太监们已经开始准备过冬的炭火，而远在江南的赋税报告却迟迟没有送到。",
        "丝绸之路上的驼铃声在这条路上已经响了千年。商队从长安出发，穿过河西走廊，越过葱岭，把东方的丝绸和瓷器带到遥远的地中海沿岸。",
        "这座古城墙上还留着当年的箭痕，深深浅浅地嵌在青砖之中。用手摸过去，粗糙的触感让人恍惚间回到了那个箭如飞蝗的下午。",
        "汴河上的漕船排成了长队，从南方运来的粮食堆满了岸边的仓库。码头上搬运工们的号子声此起彼伏，夹杂着商贩的叫卖和水手的吆喝。"
    ); }

    private static String[] dialogueHist() { return arr(
        "「大人，南方的粮船在黄河口搁浅了。如果十天内不运到，这个冬天怕是难熬。」幕僚放下文书，面色凝重。",
        "「修还是不修？」工部尚书在大殿上回奏，「如果不修，今年的洪水恐怕要淹没三个县。如果修，国库的银子只够动用四成。」",
        "「商队的人说，西域那边的铁器比咱们的还精良。他们学会了一种新的淬火方法——」商贾压低了声音，「据说是从更西边的一个国家传过来的。」"
    ); }

    private static String[] narration2Hist() { return arr(
        "历史从来不是一条直线。它像黄河一样，在广阔的土地上摇摆、改道、泛滥，然后留下一层又一层的泥沙，后人在这沉积层上面耕种生息。",
        "每一个看似必然的历史转折背后，都有一连串偶然的因素。如果那天没有下雨，如果那封信早到一个时辰，一切都会不同。",
        "读史的意义不在于记住日期和人名，而在于理解人在特定的处境下，为什么会做出那样的选择。",
        "纸张的发明比我们想象的更加重要。在它之前，知识被垄断在少数能买得起竹简和羊皮纸的人手里。有了纸，思想才有了飞翔的翅膀。"
    ); }

    private static String[] innerHist() { return arr(
        "我常常在想，那些在史书中只留下名字的人，他们有过怎样的喜怒哀乐？他们爱过谁，恨过谁，在生命的最后一刻想到的是什么？",
        "历史书上的每一行字，都是无数个体的生活被压缩之后的残影。我们永远无法真正了解一个时代。",
        "站在古战场上，闭上眼睛，风声里似乎还夹杂着当年的马嘶和呐喊。但其实什么都没有了，只有草在风里摇摆。"
    ); }

    private static String[] descHist() { return arr(
        "老城区的街巷还保留着明清时期的格局，窄而深，弯弯曲曲。青砖墙上爬满了藤蔓，在初夏的阳光下绿得发亮。",
        "博物馆的展厅里光线昏暗，那把锈迹斑斑的铁剑曾经在战场上被一个年轻人紧握在手中。他叫什么名字？没有人知道。",
        "江南水乡的石拱桥已经站了几百年，桥面上的石板被无数双脚磨得光滑如镜。桥下的水依然不急不缓地流着。",
        "古城的钟楼每到整点就会敲响，浑厚的钟声能传遍整个城区。这口钟铸造于永乐年间，上面的铭文已经被锈迹覆盖了大半。",
        "驿站遗址上只剩下几段残墙和一口枯井。当年的马蹄声、驿卒的喘息、公文上未干的墨迹，都化作了荒野中的寂静。"
    ); }

    // 心理
    private static String[] narrationPsych() { return arr(
        "咨询室的窗户很大，但来访者很少看向窗外。他们的目光要么盯着自己交握在膝盖上的手，要么在房间的角落里游移不定。",
        "情绪像天气一样有自己的节律。但不同于天气的是，你可以学会辨认云层的厚度和风的走向，从而在暴雨来临之前找到避雨的地方。",
        "我们以为自己在做选择，但很多时候是过去的经验在做选择。那些童年时形成的内在规则，至今仍在潜意识里影响着每一个决定。"
    ); }

    private static String[] dialoguePsych() { return arr(
        "「你总是在重复同一个模式，」咨询师说，「每次关系到达一定深度的时候，你就开始推开对方。不是因为你不需要亲密，而是你害怕被抛弃，所以选择先离开。」",
        "「焦虑不等于危险，」她解释道，「你的杏仁核把一封没回复的邮件解读成了威胁。证据呢？看看事实，而不是跟着感觉走。」",
        "「你现在有什么感觉？」「我不知道。」「那就先和这种'不知道'待一会儿。不需要马上给出答案。」"
    ); }

    private static String[] narration2Psych() { return arr(
        "改变的起点不是意志力，而是觉察。当你能够注意到自己的自动化反应时，你就获得了在刺激和反应之间插入一个选择空间的能力。",
        "依恋理论告诉我们，人类对亲密关系的基本需求不是软弱的标志，而是进化的产物。我们天生就需要被看见、被理解、被回应。",
        "CBT的核心思想并不复杂：不是事件本身导致了我们的情绪，而是我们对事件的解读导致了情绪。改变解读，就改变了情绪。"
    ); }

    private static String[] innerPsych() { return arr(
        "有时候我在想，如果我能看到自己的思维模式，就像看到一个物体的内部结构一样清晰，我是不是就能修好那些一直卡住的地方？",
        "最难的不是原谅别人，而是原谅自己。为什么我可以理解朋友的错误，却对自己的过失如此苛责？",
        "今天我终于做了那件拖了三个月的事。做完之后发现，它的难度大概只有我在拖延时想象的三分之一。",
        "当我说'我没事'的时候，其实是有事的。但我不确定对方是否真的想听，也不确定自己是否能把那些复杂的感受组织成可理解的语言。"
    ); }

    private static String[] descPsych() { return arr(
        "沙盘上的微缩人偶站成了一个圈。她的手在一排人偶上方悬停了几秒，最后拿起了角落里那个背对着所有人的小人。",
        "情绪日记摊开在桌上。她深呼吸了一次，然后开始写：'今天在会议上，当领导提到我的项目时，我感到——'",
        "窗台上那盆绿萝已经养了三年。这个微小的成就在某些日子里成了支撑她的锚点。",
        "咨询室里有一张沙盘和一些小人偶、树木和房子的模型。它们静静地待在那里，等待来访者赋予它们故事。"
    ); }

    // 人文
    private static String[] narrationHuman() { return arr(
        "菜市场的清晨是一天中最有生命力的时刻。小贩的吆喝声、顾客的讨价还价、活鱼的拍水声，所有的声音混在一起，构成了城市最真实的底色。",
        "在城市化的进程当中，一个又一个老社区正在消失。随之消失的不仅是被拆除的建筑，还有邻里之间延续了几十年的交往方式。",
        "屏幕正在重塑我们感知世界的方式。我们越来越习惯于通过一个方形的窗口来观看生活。"
    ); }

    private static String[] dialogueHuman() { return arr(
        "「你小时候过年是什么样的？」她问。「整个村子的人都会互相串门，孩子们在巷子里放鞭炮。现在大家都抱着手机在各自的房间里抢红包。」",
        "「传统手艺最怕的不是没人学，」老木匠说，「而是大家觉得它和自己没关系。」",
        "「你不觉得奇怪吗？我们有几千个在线'好友'，但真正需要帮助的时候，能找的人不超过五个。」"
    ); }

    private static String[] narration2Human() { return arr(
        "食物从来不只是食物。它承载着记忆、身份和情感。当你离开家乡很多年之后再吃到小时候的味道，那种感觉就像被瞬间传送回了过去。",
        "现代生活的悖论：我们比以往任何时候都更互联，却感到前所未有的孤独。通讯录里有几百个联系人，深夜能打的电话不超过三个。",
        "公共空间的衰落是当代城市最显著的特征之一。人们从广场退回到咖啡馆，又从咖啡馆退回到自己的沙发和屏幕前。"
    ); }

    private static String[] innerHuman() { return arr(
        "有时候我刻意把手机留在家里，一个人去菜市场闲逛。在讨价还价和挑选蔬菜的过程中，我感受到了某种久违的真实。",
        "旅行最迷人的不是风景，而是在异乡的某个瞬间，你忽然理解了另一种完全不同的生活方式也有其内在的合理性和美感。",
        "我越来越觉得，现代人最大的奢侈不是买什么东西，而是有一段不被打扰的时间。"
    ); }

    private static String[] descHuman() { return arr(
        "夜市在黄昏时分逐渐苏醒。推车陆续摆出来，白炽灯串成一条暖黄色的河。烤串的烟雾混合着各种香料的气味。",
        "老茶馆里保留着几十年前的装潢。墙上挂着退了色的字画，竹帘半卷。几个老人围着一张方桌，面前放着盖碗茶。",
        "清晨的公园里，一群中老年人在打太极。动作很慢，但每一式都有一种不可动摇的稳定。周围跑步的年轻人从他们身边经过。",
        "地铁车厢里挤满了下班的人，每个人脸上都带着相同的疲惫。有人戴着耳机闭目养神，有人刷着手机屏幕。"
    ); }

    // 哲学
    private static String[] narrationPhil() { return arr(
        "哲学始于惊讶。当一个孩子第一次问'为什么天是蓝的'时，他不只是在问物理原因。他真正想问的是：这个世界为什么会是这样而不是别样？",
        "在确定性与不确定性之间，有一片广阔的中间地带。正是在这片地带里，思想才有了呼吸的空间。",
        "自由不仅仅意味着能够做选择，更意味着必须为自己的选择承担责任。萨特说人被判处了自由，大概就是这个意思。"
    ); }

    private static String[] dialoguePhil() { return arr(
        "「你凭什么认为你的道德判断是对的？」{0}问道。「凭我们身处这个对话之中，」{1}回答，「道德本身就是在对话中建构的。」",
        "「有意义的人生是什么？」老者笑了起来，「我年轻的时候也一直在找这个问题的答案。现在只觉得，不是先有意义然后去活，而是先活，意义会在过程中自己浮现。」"
    ); }

    private static String[] narration2Phil() { return arr(
        "语言不仅仅是描述世界的工具，它本身就是世界的一部分。不同的语言切割现实的方式不同，因此说不同语言的人，实际上生活在略有不同的世界里。",
        "怀疑主义不应该成为终点，而应该成为起点。从怀疑出发，不是为了陷入虚无，而是为了找到那些经得起怀疑的东西。",
        "康德区分了现象和物自体——我们永远只能认识事物向我们呈现的样子，而无法认识事物本身。这个区分至今仍是哲学的核心问题。"
    ); }

    private static String[] innerPhil() { return arr(
        "每当我感到困惑的时候，我就会回到一个最基本的问题：我到底知道什么？不是我认为我知道，而是我确实知道。这个问题每次都能把我带回原点。",
        "痛苦的价值是什么？也许痛苦本身没有价值，但我们对痛苦的反应可以产生价值。",
        "如果死后什么都没有，那我们活着的意义在哪里？反过来说——正是因为生命有限，每一个选择才有了重量。"
    ); }

    private static String[] descPhil() { return arr(
        "图书馆哲学区的那几排书架之间有一种特殊的安静。站在这些书架之间，你几乎能听到跨越千年的对话在延续。",
        "山间小径的两边长满了蕨类植物，在晨露中反射着细碎的光。走在这样的小路上，人会不自觉地放慢脚步，思绪也跟着变得清晰起来。",
        "深夜的书房里，一盏台灯把桌面照出一小圈温暖的光。摊开的书页上还留着刚刚用铅笔划过的痕迹。"
    ); }

    // 商业
    private static String[] narrationBiz() { return arr(
        "创业者的早晨通常从一杯咖啡和一堆数据开始。昨天的转化率下降了三个百分点，用户留存出现了异常的波动。",
        "市场并不会为最好的产品买单，只会为最契合需求的产品买单。这两个概念之间的差距，是无数创业公司用失败填平的。",
        "战略的核心不是选择做什么，而是选择不做什么。每一次说'不'，都在定义你到底是一家什么样的公司。"
    ); }

    private static String[] dialogueBiz() { return arr(
        "「我们最大的错误，」CEO在复盘会上说，「不是做了一个失败的决定，而是太晚才承认那个决定是失败的。」",
        "「你打算怎么应对竞争？」投资人问。创始人想了想：「我不打算应对竞争。我打算让他们来应对客户。」",
        "「数据不会说谎，但人们会选择性地解读数据。」分析师指着图表，「你看这条线的时候看到的可能是增长，我看到的是增速放缓。我们说的是同一组数据。」"
    ); }

    private static String[] narration2Biz() { return arr(
        "飞轮效应的前提是每一个环节之间要有真实的因果关联。不是所有事情都适合用飞轮的逻辑去思考。",
        "企业文化的真正定义不是墙上贴的标语，而是当CEO不在场的时候，每个人做决策时共同遵循的那套默认假设。",
        "第二曲线理论的美妙之处在于它迫使你在最好的时候开始思考变革——而这恰恰是人性和组织最抗拒的。"
    ); }

    private static String[] innerBiz() { return arr(
        "我曾以为做一个好产品就够了。后来发现酒香也怕巷子深。再后来发现巷子深不是问题，问题是连巷子都不在目标用户的日常路线上。",
        "最让人焦虑的不是现在不够好，而是不知道不够好的原因是什么。只要找到原因，再复杂的问题都会变成可执行的清单。",
        "今天面试了一个候选人，她问了我一个问题：'你们公司五年后还在吗？'我发现自己竟然没法毫不犹豫地说'在'。"
    ); }

    private static String[] descBiz() { return arr(
        "会议室的白板上写满了架构图和指标。窗外的天色已经暗下来了，但这间屋子里的人显然不打算在得出结论之前离开。",
        "开放式办公区里键盘声此起彼伏，几块大屏幕实时显示着各种业务数据。",
        "车库改造的办公室里弥漫着咖啡和速食面的气味。墙上贴着一张手写的标语：'Ship It.'。",
        "路演大厅里，创业者正在台上演示产品。台下的投资人们面无表情，但他们的手指在手机上快速地搜索着这家公司的相关信息。"
    ); }
}
