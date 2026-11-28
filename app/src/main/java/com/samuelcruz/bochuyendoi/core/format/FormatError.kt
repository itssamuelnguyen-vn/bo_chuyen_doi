package com.samuelcruz.bochuyendoi.core.format

/** Dữ liệu tải về / dán vào không đúng định dạng. Thông báo viết cho người dùng. */
class FormatError(message: String) : Exception(message)
