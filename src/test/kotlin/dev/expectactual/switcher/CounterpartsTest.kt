package dev.expectactual.switcher

import com.intellij.facet.FacetManager
import com.intellij.facet.FacetTypeRegistry
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.application.WriteAction
import com.intellij.openapi.module.Module
import com.intellij.openapi.roots.ModuleRootModificationUtil
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.psi.PsiManager
import com.intellij.testFramework.HeavyPlatformTestCase
import com.intellij.testFramework.IndexingTestUtil
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.PsiTestUtil
import com.intellij.util.concurrency.AppExecutorUtil
import org.jetbrains.kotlin.cli.common.arguments.K2JVMCompilerArguments
import org.jetbrains.kotlin.cli.common.arguments.K2MetadataCompilerArguments
import org.jetbrains.kotlin.cli.common.arguments.K2NativeCompilerArguments
import org.jetbrains.kotlin.config.CompilerSettings
import org.jetbrains.kotlin.config.KotlinModuleKind
import org.jetbrains.kotlin.idea.facet.KotlinFacet
import org.jetbrains.kotlin.idea.facet.KotlinFacetType
import org.jetbrains.kotlin.platform.TargetPlatform
import org.jetbrains.kotlin.platform.jvm.JvmPlatforms
import org.jetbrains.kotlin.platform.jvm.isJvm
import org.jetbrains.kotlin.platform.konan.NativePlatforms
import org.jetbrains.kotlin.platform.konan.isNative
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import java.util.concurrent.Callable

/** Resolves counterparts across real common, Android and iOS source set modules. */
class CounterpartsTest : HeavyPlatformTestCase() {

    private lateinit var android: KtFile
    private lateinit var ios: KtFile

    override fun setUp() {
        super.setUp()
        val jvm = JvmPlatforms.defaultJvmPlatform
        val native = NativePlatforms.unspecifiedNativePlatform
        val shared = TargetPlatform(jvm.componentPlatforms + native.componentPlatforms)

        sourceSet(
            "commonMain", shared, null,
            """
            package demo
            expect class Storage
            expect fun greet(name: Int)
            expect fun greet(name: Storage)
            """,
        )
        val commonModule = module("commonMain")
        android = sourceSet(
            "androidMain", jvm, commonModule,
            """
            package demo
            actual class Storage
            actual fun greet(name: Int) {}
            actual fun greet(name: Storage) {}
            """,
        )
        ios = sourceSet(
            "iosMain", native, commonModule,
            """
            package demo
            class NativeStorage
            actual typealias Storage = NativeStorage
            actual fun greet(name: Int) {}
            actual fun greet(name: Storage) {}
            """,
        )
        IndexingTestUtil.waitUntilIndexesAreReady(project)
    }

    fun testActualListsOnlySiblingActual() =
        assertEquals(listOf("iosMain"), counterparts(android, "Storage"))

    fun testActualTypealiasListsOnlySiblingActual() =
        assertEquals(listOf("androidMain"), counterparts(ios, "Storage"))

    fun testOverloadsAreNotMixedUp() {
        assertEquals(listOf("iosMain"), counterparts(android, "greet", overload = 0))
        assertEquals(listOf("iosMain"), counterparts(android, "greet", overload = 1))
    }

    private fun counterparts(file: KtFile, name: String, overload: Int = 0): List<String> {
        val declaration = file.declarations.filterIsInstance<KtNamedDeclaration>()
            .filter { it.name == name }[overload]
        val future = ReadAction.nonBlocking(Callable {
            findCounterparts(declaration).map { it.sourceSet }
        }).submit(AppExecutorUtil.getAppExecutorService())
        return PlatformTestUtil.waitForFuture(future, 30_000)
    }

    private fun module(name: String): Module =
        com.intellij.openapi.module.ModuleManager.getInstance(project).findModuleByName(name)!!

    private fun sourceSet(name: String, platform: TargetPlatform, dependsOn: Module?, code: String): KtFile {
        val module = createModule(name)
        val file = WriteAction.computeAndWait<com.intellij.openapi.vfs.VirtualFile, Throwable> {
            val root = VfsUtil.createDirectoryIfMissing(getOrCreateProjectBaseDir(), "app/src/$name/kotlin")!!
            PsiTestUtil.addSourceRoot(module, root)
            root.createChildData(this, "Storage.$name.kt").also { VfsUtil.saveText(it, code.trimIndent()) }
        }
        dependsOn?.let { ModuleRootModificationUtil.addDependency(module, it) }

        val manager = FacetManager.getInstance(module)
        @Suppress("UNCHECKED_CAST")
        val type = FacetTypeRegistry.getInstance().findFacetType(KotlinFacetType.ID) as KotlinFacetType<*>
        val facet = createFacet(manager, type)
        facet.configuration.settings.apply {
            useProjectSettings = false
            // A Gradle sync provides these; without them Kotlin treats every module as plain JVM.
            compilerArguments = when {
                platform.isJvm() -> K2JVMCompilerArguments()
                platform.isNative() -> K2NativeCompilerArguments()
                else -> K2MetadataCompilerArguments()
            }.apply { multiPlatform = true }
            compilerSettings = CompilerSettings()
            targetPlatform = platform
            isHmppEnabled = true
            kind = KotlinModuleKind.SOURCE_SET_HOLDER
            dependsOnModuleNames = listOfNotNull(dependsOn?.name)
        }
        WriteAction.runAndWait<Throwable> {
            manager.createModifiableModel().apply { addFacet(facet); commit() }
        }
        return PsiManager.getInstance(project).findFile(file) as KtFile
    }

    private fun <C : org.jetbrains.kotlin.idea.facet.KotlinFacetConfiguration> createFacet(
        manager: FacetManager,
        type: KotlinFacetType<C>,
    ): KotlinFacet = manager.createFacet(type, type.presentableName, null)
}
