package com.lentmanager.app.network

class ApiException(val statusCode: Int, message: String) : Exception(message)

class NotLoggedInException : Exception("서버 URL/로그인 정보가 없습니다")
