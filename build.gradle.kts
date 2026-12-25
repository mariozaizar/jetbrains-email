import org.jetbrains.changelog.Changelog
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.changelog")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation("junit:junit:4.13.2")

    intellijPlatform {
        val localIdePath = providers.gradleProperty("localIdePath").orNull
        val targetIde = providers.gradleProperty("ide").orNull?.lowercase()
        when {
            !localIdePath.isNullOrBlank() -> local(localIdePath)
            targetIde == "idea" -> intellijIdea("2026.1.5")
            else -> rubymine("2026.1.5")
        }
        bundledPlugin("org.jetbrains.plugins.textmate")
        testFramework(TestFrameworkType.Platform)
    }
}

intellijPlatform {
    pluginConfiguration {
        id = "io.github.mariozaizar.email"
        name = "Email"
        version = project.version.toString()
        description = """
            RFC 5322, MIME, and MBOX email language support for JetBrains IDEs (RubyMine, IntelliJ IDEA, WebStorm, PyCharm, GoLand, Rider, and more).
            <br/><br/>
            <ul>
                <li><b>Syntax highlighting</b> for <code>.eml</code>, <code>.mbox</code>, <code>.mbx</code>, <code>.mboxz</code>, and <code>.msg</code> files via a bundled TextMate grammar with embedded HTML, XML, JSON, and Diff support.</li>
                <li><b>Sanitized Email Preview &amp; Settings</b>: in-IDE JCEF preview (<code>Email -&gt; Preview Contents</code>) blocking scripts and remote tracking pixels by default, plus <b>Settings | Tools | Email</b> for hover previews, remote images, and Language Server configuration.</li>
                <li><b>Native Email Menu &amp; Templates</b>: right-click <b>Email</b> and <b>Tools | Email</b> submenus for Preview Contents, Save Attachment, See Delivery Report, Anonymize Email Addresses, Base64/Quoted-Printable/Encoded-Words transforms, and built-in Templates (<code>eml-plain</code>, <code>eml-html</code>, <code>eml-multipart</code>).</li>
                <li><b>Language Server intelligence</b> powered by <code>email-language-server</code>: hover previews for Base64 blocks, RFC 2047 headers, and timestamps; Structure view &amp; breadcrumbs; and MIME folding.</li>
            </ul>
        """.trimIndent()

        changeNotes = provider {
            changelog.renderItem(
                changelog.getOrNull(project.version.toString()) ?: changelog.getUnreleased(),
                Changelog.OutputType.HTML,
            )
        }

        ideaVersion {
            sinceBuild = "261.26222"
        }

        vendor {
            name = "Mario Zaizar"
            url = "https://github.com/mariozaizar/jetbrains-email"
        }
    }

    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }

    pluginVerification {
        ides {
            recommended()
        }
    }
}

changelog {
    groups.empty()
    repositoryUrl = providers.gradleProperty("pluginRepositoryUrl")
}

tasks {
    wrapper {
        gradleVersion = "9.9.2"
    }
}
