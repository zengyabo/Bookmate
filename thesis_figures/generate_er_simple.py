from PIL import Image, ImageDraw, ImageFont
import os

width, height = 1600, 1000
img = Image.new('RGB', (width, height), 'white')
draw = ImageDraw.Draw(img)

try:
    font_title = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 36)
    font_entity = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 22)
    font_rel = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 20)
    font_card = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 18)
except:
    font_title = ImageFont.load_default()
    font_entity = ImageFont.load_default()
    font_rel = ImageFont.load_default()
    font_card = ImageFont.load_default()

title = "图4-5 系统整体实体关系图"
bbox = draw.textbbox((0, 0), title, font=font_title)
title_w = bbox[2] - bbox[0]
draw.text(((width - title_w) // 2, 20), title, fill='black', font=font_title)

def get_rect_edge(cx, cy, w, h, tx, ty):
    dx, dy = tx - cx, ty - cy
    if dx == 0 and dy == 0:
        return cx, cy
    hw, hh = w / 2, h / 2
    if abs(dx) * hh > abs(dy) * hw:
        t = hw / abs(dx)
    else:
        t = hh / abs(dy)
    return cx + dx * t, cy + dy * t

def get_diamond_edge(cx, cy, size, tx, ty):
    dx, dy = tx - cx, ty - cy
    if dx == 0 and dy == 0:
        return cx, cy
    adx, ady = abs(dx), abs(dy)
    if adx == 0:
        return cx, cy + size * (1 if dy > 0 else -1)
    if ady == 0:
        return cx + size * (1 if dx > 0 else -1), cy
    t = size / (adx + ady)
    return cx + dx * t, cy + dy * t

# 实体: (center_x, center_y, w, h, text)
entities = [
    # 中心 - 用户
    (800, 300, 140, 70, "用户"),
    # 左侧 - 书籍（上方）
    (250, 150, 120, 60, "书籍"),
    # 左侧 - 书架（中间）
    (250, 350, 120, 60, "书架"),
    # 左侧 - 书评（下方）
    (250, 550, 120, 60, "书评"),
    # 右侧 - 动态（上方）
    (1350, 150, 120, 60, "动态"),
    # 右侧 - 评论（中间）
    (1350, 350, 120, 60, "评论"),
    # 底部左 - 通知
    (500, 750, 140, 60, "通知"),
    # 底部右 - 成就
    (1100, 750, 140, 60, "成就"),
]

# 关系: (center_x, center_y, size, text)
# 左侧关系放在实体左边，避免连线穿过实体
relations = [
    # 用户-书籍：收藏
    (525, 225, 40, "收藏"),
    # 用户-书架：创建
    (525, 325, 40, "创建"),
    # 书籍-书架：包含（放在实体左侧）
    (100, 250, 40, "包含"),
    # 用户-书评：撰写
    (525, 425, 40, "撰写"),
    # 书籍-书评：被评（放在实体左侧，避免穿过书架）
    (100, 450, 40, "被评"),
    # 用户-动态：发布
    (1075, 225, 40, "发布"),
    # 用户-评论：发表
    (1075, 325, 40, "发表"),
    # 动态-评论：包含（放在实体右侧）
    (1500, 250, 40, "包含"),
    # 用户-用户：关注（自引用，放在用户上方）
    (800, 150, 40, "关注"),
    # 用户-通知：接收
    (650, 525, 40, "接收"),
    # 用户-成就：获得
    (950, 525, 40, "获得"),
]

# 连线定义
lines = [
    (0, 1, 0, "M", "N"),   # 用户-收藏-书籍
    (0, 2, 1, "1", "N"),   # 用户-创建-书架
    (1, 2, 2, "1", "N"),   # 书籍-包含-书架
    (0, 3, 3, "1", "N"),   # 用户-撰写-书评
    (1, 3, 4, "1", "N"),   # 书籍-被评-书评
    (0, 4, 5, "1", "N"),   # 用户-发布-动态
    (0, 5, 6, "1", "N"),   # 用户-发表-评论
    (4, 5, 7, "1", "N"),   # 动态-包含-评论
    (0, 0, 8, "M", "N"),   # 用户-关注-用户（自引用）
    (0, 6, 9, "1", "N"),   # 用户-接收-通知
    (0, 7, 10, "M", "N"),  # 用户-获得-成就
]

# 画实体
for i, (ecx, ecy, ew, eh, text) in enumerate(entities):
    x, y = ecx - ew // 2, ecy - eh // 2
    draw.rectangle([x, y, x + ew, y + eh], outline='black', width=3)
    bbox = draw.textbbox((0, 0), text, font=font_entity)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    draw.text((ecx - tw // 2, ecy - th // 2), text, fill='black', font=font_entity)

# 画关系
for i, (rcx, rcy, rsize, text) in enumerate(relations):
    points = [(rcx, rcy - rsize), (rcx + rsize, rcy), (rcx, rcy + rsize), (rcx - rsize, rcy)]
    draw.polygon(points, outline='black', width=3)
    bbox = draw.textbbox((0, 0), text, font=font_rel)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    draw.text((rcx - tw // 2, rcy - th // 2), text, fill='black', font=font_rel)

# 画连线
for e1_idx, e2_idx, r_idx, c1, c2 in lines:
    rcx, rcy, rsize, _ = relations[r_idx]
    
    # 实体1到关系
    e1cx, e1cy, e1w, e1h, _ = entities[e1_idx]
    e1_edge = get_rect_edge(e1cx, e1cy, e1w, e1h, rcx, rcy)
    r_edge1 = get_diamond_edge(rcx, rcy, rsize, e1cx, e1cy)
    draw.line([e1_edge, r_edge1], fill='black', width=2)
    
    # 实体2到关系
    e2cx, e2cy, e2w, e2h, _ = entities[e2_idx]
    e2_edge = get_rect_edge(e2cx, e2cy, e2w, e2h, rcx, rcy)
    r_edge2 = get_diamond_edge(rcx, rcy, rsize, e2cx, e2cy)
    draw.line([e2_edge, r_edge2], fill='black', width=2)
    
    # 基数标注
    mid_x1 = (e1_edge[0] + r_edge1[0]) // 2
    mid_y1 = (e1_edge[1] + r_edge1[1]) // 2
    draw.text((mid_x1 - 10, mid_y1 - 10), c1, fill='black', font=font_card)
    
    mid_x2 = (e2_edge[0] + r_edge2[0]) // 2
    mid_y2 = (e2_edge[1] + r_edge2[1]) // 2
    draw.text((mid_x2 - 10, mid_y2 - 10), c2, fill='black', font=font_card)

output_path = os.path.join(os.path.dirname(__file__), '图4-5_系统整体ER图.jpg')
img.save(output_path, 'JPEG', quality=95)
print(f"已保存: {output_path}")
