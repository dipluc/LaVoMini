import re
import zipfile

JAR = r"d:\Áo Sạch\app\build\intermediates\compile_and_runtime_r_class_jar\debug\processDebugResources\R.jar"
z = zipfile.ZipFile(JAR)
data = z.read("com/example/myapplication/R$id.class")
strs = re.findall(rb"[ -~]{4,}", data)
print("total strings", len(strs))
for needle in (b"chi_ti", b"qu_n_m", b"top_bar", b"content_scroll", b"shopName"):
    hits = [s for s in strs if needle in s]
    print(needle, len(hits), hits[:3])
