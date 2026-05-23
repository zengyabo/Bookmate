from PIL import Image, ImageDraw, ImageFont
import os
import math

# 创建白色背景图片
width, height = 1800, 1000
img = Image.new('RGB', (width, height), 'white')
draw = ImageDraw.Draw(img)

# 加载字体
try:
    font_title = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 32)
    font_entity = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 18)
    font_rel = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 16)
    font_card = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 16)
except:
    font_title = ImageFont.load_default()
    font_entity = ImageFont.load_default()
    font_rel = ImageFont.load_default()
    font_card = ImageFont.load_default()

# 标题
title = "图4-5 系统整体E-R图"
bbox = draw.textbbox((0, 0), title, font=font_title)
title_w = bbox[2] - bbox[0]
draw.text(((width - title_w) // 2, 15), title, fill='black', font=font_title)

# 实体定义: (center_x, center_y, w, h, text)
entities = [
    (120, 150, 100, 50, "用户 User"),
    (120, 350, 100, 50, "书籍 Book"),
    (350, 150, 100, 50, "动态 Post"),
    (580, 150, 100, 50, "评论 Comment"),
    (120, 550, 120, 50, "书架项 BookshelfItem"),
    (350, 350, 100, 50, "书评 Review"),
    (350, 550, 100, 50, "关注 Follow"),
    (580, 350, 100, 50, "通知 Notification"),
    (580, 550, 100, 50, "成就 Achievement"),
    (800, 150, 140, 50, "用户成就 UserAchievement"),
    (800, 350, 140, 50, "阅读历史 ReadingHistory"),
    (800, 550, 140, 50, "书签笔记 BookmarkNote"),
    (1050, 150, 140, 50, "AI对话 AiChatHistory"),
    (1050, 350, 140, 50, "阅读挑战 ReadingChallenge"),
    (1050, 550, 120, 50, "读书小组 BookGroup"),
    (1300, 350, 120, 50, "小组帖子 GroupPost"),
    (1300, 150, 100, 50, "举报 Report"),
    (1300, 550, 120, 50, "收藏 FavoriteItem"),
]

# 关系定义: (center_x, center_y, size, text)
relations = [
    (235, 150, 30, "拥有"),
    (465, 150, 30, "发布"),
    (465, 250, 30, "评论"),
    (235, 250, 30, "加入"),
    (235, 450, 30, "撰写"),
    (465, 450, 30, "关注"),
    (690, 150, 30, "发送"),
    (690, 250, 30, "解锁"),
    (690, 450, 30, "阅读"),
    (920, 150, 30, "收藏"),
    (920, 250, 30, "参与"),
    (920, 450, 30, "加入"),
    (1170, 250, 30, "发布"),
    (1170, 150, 30, "举报"),
]

# 连线: (entity_idx, rel_idx, card1, card2)
lines = [
    (0, 0, "1", "N"),
    (2, 1, "1", "N"),
    (3, 2, "1", "N"),
    (0, 2, "1", "N"),
    (0, 3, "1", "N"),
    (1, 3, "1", "N"),
    (0, 4, "1", "N"),
    (1, 4, "1", "N"),
    (0, 5, "M", "N"),
    (6, 5, "M", "N"),
    (0, 6, "1", "N"),
    (0, 7, "M", "N"),
    (8, 7, "1", "N"),
    (0, 8, "1", "N"),
    (1, 8, "1", "N"),
    (0, 9, "1", "N"),
    (17, 9, "1", "N"),
    (0, 10, "M", "N"),
    (0, 11, "M", "N"),
    (14, 11, "1", "N"),
    (14, 12, "1", "N"),
    (15, 12, "1", "N"),
    (0, 13, "1", "N"),
    (16, 13, "1", "N"),
]

# 画实体矩形
for cx, cy, w, h, text in entities:
    x, y = cx - w // 2, cy - h // 2
    draw.rectangle([x, y, x + w, y + h], outline='black', width=2)
    bbox = draw.textbbox((0, 0), text, font=font_entity)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    draw.text((cx - tw // 2, cy - th // 2), text, fill='black', font=font_entity)

# 画关系菱形
for cx, cy, size, text in relations:
    points = [(cx, cy - size), (cx + size, cy), (cx, cy + size), (cx - size, cy)]
    draw.polygon(points, outline='black', width=2)
    bbox = draw.textbbox((0, 0), text, font=font_rel)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    draw.text((cx - tw // 2, cy - th // 2), text, fill='black', font=font_rel)

# 画连线和基数
for e_idx, r_idx, c1, c2 in lines:
    ecx, ecy, ew, eh, _ = entities[e_idx]
    rcx, rcy, rsize, _ = relations[r_idx]
    
    dx = rcx - ecx
    dy = rcy - ecy
    dist = math.sqrt(dx * dx + dy * dy)
    if dist == 0:
        continue
    dx, dy = dx / dist, dy / dist
    
    # 实体边界点
    if abs(dx) > abs(dy):
        ex = ecx + (ew // 2) * (1 if dx > 0 else -1)
        ey = ecy + (ew // 2) * dy / abs(dx)
    else:
        ey = ecy + (eh // 2) * (1 if dy > 0 else -1)
        ex = ecx + (eh // 2) * dx / abs(dy)
    
    # 菱形边界点
    lx = rcx - rsize * (1 if dx > 0 else -1) if abs(dx) > abs(dy) else rcx - rsize * dx / abs(dy) * (rsize / max(abs(dx), abs(dy)))
    ly = rcy - rsize * (1 if dy > 0 else -1) if abs(dy) >= abs(dx) else rcy - rsize * dy / abs(dx) * (rsize / max(abs(dx), abs(dy)))
    
    # 简化：直接连线
    draw.line([(ecx, ecy), (rcx, rcy)], fill='black', width=2)
    
    # 基数标注
    mid_x = (ecx + rcx) // 2
    mid_y = (ecy + rcy) // 2
    offset_x = -15 if dx > 0 else 15
    offset_y = -15
    
    draw.text((mid_x + offset_x, mid_y + offset_y), f"{c1}:{c2}", fill='black', font=font_card)

# 保存图片
output_path = os.path.join(os.path.dirname(__file__), '图4-5_系统整体ER图.jpg')
img.save(output_path, 'JPEG', quality=95)
print(f"已保存: {output_path}")
