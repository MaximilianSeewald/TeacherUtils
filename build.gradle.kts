plugins {
    kotlin("jvm") version "2.2.20" apply false
    id("io.ktor.plugin") version "3.4.3" apply false
    kotlin("plugin.serialization") version "2.2.20" apply false
}

tasks.register<Exec>("buildFrontend") {
    workingDir = file("webapp")
    commandLine(if (System.getProperty("os.name").lowercase().contains("windows")) "npm.cmd" else "npm", "run", "build")
}

tasks.register("packageTeacherUtils") {
    dependsOn("buildFrontend")
    dependsOn(":backend:buildFatJar")
    doLast {
        val deployDir = file("deploy")
        deployDir.mkdirs()
        file("backend/build/libs/teacher-utils.jar").copyTo(file("deploy/teacher-utils.jar"), overwrite = true)
        file("webapp/dist/teacher-utils/browser").copyRecursively(file("deploy/app/browser"), overwrite = true)
    }
}
