pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "LentManager"
include(":app")
// server/는 의도적으로 별도 Gradle 빌드다 (server/settings.gradle.kts). 이유:
// Android Gradle Plugin은 :app을 구성할 때 Android SDK를 요구하는데, server 이미지를
// 빌드하는 Docker 컨테이너에는 Android SDK가 없다. 같은 멀티모듈 빌드에 묶으면 서버만
// 빌드하려 해도 :app 구성 단계에서 실패한다 — docs/ARCHITECTURE.md 참고.
