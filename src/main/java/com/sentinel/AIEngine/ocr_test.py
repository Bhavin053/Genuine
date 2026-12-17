import pytesseract
from PIL import Image

# Tesseract executable location
pytesseract.pytesseract.tesseract_cmd = (
    r"C:\Program Files\Tesseract-OCR\tesseract.exe"
)

# Load test image
image = Image.open("ocr_test.png")

# Extract text
extracted_text = pytesseract.image_to_string(
    image,
    lang="eng"
)

print("\n========== OCR RESULTS ==========\n")
print(extracted_text)
print("\n=================================")