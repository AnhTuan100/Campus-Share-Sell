// Selection feedback only. The backend verifies actual image content and dimensions.
export function productImageSelectionError(file: File | null): string {
  if (!file) return '';
  if (file.size === 0) return 'Ảnh không có dữ liệu. Vui lòng chọn ảnh khác.';
  if (file.size > 5 * 1024 * 1024) return 'Ảnh tối đa 5 MB. Vui lòng chọn ảnh nhỏ hơn.';
  if (file.type && !['image/jpeg', 'image/png', 'application/octet-stream'].includes(file.type)) {
    return 'Chỉ hỗ trợ ảnh JPEG hoặc PNG. Vui lòng chọn ảnh khác.';
  }
  return '';
}
