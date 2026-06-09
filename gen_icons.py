"""
生成Android APP所需的PNG图标和占位图
"""
import struct
import zlib
import os

def create_png(width, height, pixels, path):
    """创建PNG文件"""
    def png_chunk(chunk_type, data):
        c = chunk_type + data
        return struct.pack('>I', len(data)) + c + struct.pack('>I', zlib.crc32(c) & 0xffffffff)

    # IHDR
    ihdr_data = struct.pack('>IIBBBBB', width, height, 8, 2, 0, 0, 0)  # 8bit RGB
    # 将pixels转换为RGBA
    rows = []
    for y in range(height):
        row = b'\x00'  # filter type = None
        for x in range(width):
            r, g, b, a = pixels[y][x]
            row += bytes([r, g, b, a])
        rows.append(row)

    # IHDR需要是RGBA
    ihdr_data = struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0)  # 8bit RGBA
    raw_data = b''.join(rows)
    compressed = zlib.compress(raw_data, 9)

    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n')
        f.write(png_chunk(b'IHDR', ihdr_data))
        f.write(png_chunk(b'IDAT', compressed))
        f.write(png_chunk(b'IEND', b''))

def make_icon(size, path):
    """创建相机图标"""
    pixels = []
    cx, cy = size // 2, size // 2
    r = size // 2 - 2
    for y in range(size):
        row = []
        for x in range(size):
            # 渐变背景
            bg_r = 31 + int((x / size) * 50)
            bg_g = 31 + int((y / size) * 50)
            bg_b = 100

            # 圆形遮罩
            dist = ((x - cx)**2 + (y - cy)**2) ** 0.5
            if dist < r:
                alpha = 255
                # 相机图案
                cam_x = (x - cx) / r
                cam_y = (y - cy) / r
                # 相机主体轮廓
                in_body = abs(cam_x) < 0.65 and abs(cam_y) < 0.4
                # 镜头
                in_lens = (cam_x**2 + cam_y**2) < 0.22
                in_lens_ring = (cam_x**2 + cam_y**2) < 0.28
                # 顶部凸起
                in_bump = abs(cam_x) < 0.2 and -0.6 < cam_y < -0.38

                if in_lens:
                    row.append((79, 195, 247, 255))  # 蓝色镜头
                elif in_lens_ring:
                    row.append((255, 255, 255, 255))  # 白色镜头环
                elif in_body or in_bump:
                    row.append((255, 255, 255, 220))  # 白色机身
                else:
                    row.append((bg_r, bg_g, bg_b, alpha))
            else:
                row.append((0, 0, 0, 0))
        pixels.append(row)
    create_png(size, size, pixels, path)
    print(f"Created: {path}")

def make_placeholder(size, path):
    """创建占位图"""
    pixels = []
    for y in range(size):
        row = []
        for x in range(size):
            # 棋盘格背景
            tile = 8
            if (x // tile + y // tile) % 2 == 0:
                row.append((50, 50, 50, 255))
            else:
                row.append((70, 70, 70, 255))
        pixels.append(row)
    create_png(size, size, pixels, path)
    print(f"Created: {path}")

if __name__ == '__main__':
    base = r"C:\Users\Administrator\WorkBuddy\2026-06-09-07-27-25\PhotoSlideshow\app\src\main\res\drawable"
    make_icon(96, os.path.join(base, "ic_launcher.png"))
    make_placeholder(80, os.path.join(base, "placeholder_photo.png"))
    print("All icons generated!")
