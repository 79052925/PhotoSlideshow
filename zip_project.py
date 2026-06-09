"""
打包项目为ZIP文件，方便传输到有Android Studio的环境中编译
"""
import zipfile
import os

def zip_project(src_dir, output_zip):
    with zipfile.ZipFile(output_zip, 'w', zipfile.ZIP_DEFLATED) as zf:
        for root, dirs, files in os.walk(src_dir):
            # 排除不需要的目录
            dirs[:] = [d for d in dirs if d not in ['.gradle', 'build', '.idea', '__pycache__']]
            for file in files:
                filepath = os.path.join(root, file)
                arcname = os.path.relpath(filepath, os.path.dirname(src_dir))
                zf.write(filepath, arcname)
                print(f"Added: {arcname}")

src = r"C:\Users\Administrator\WorkBuddy\2026-06-09-07-27-25\PhotoSlideshow"
out = r"C:\Users\Administrator\WorkBuddy\2026-06-09-07-27-25\PhotoSlideshow_Android.zip"
zip_project(src, out)
print(f"\n✅ 打包完成: {out}")
