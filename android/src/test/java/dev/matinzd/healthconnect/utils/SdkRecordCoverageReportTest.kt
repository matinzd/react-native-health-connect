package dev.matinzd.healthconnect.utils

import androidx.health.connect.client.records.Record
import dev.matinzd.healthconnect.records.ReflectiveRecordAdapter
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier
import java.util.jar.JarFile
import kotlin.reflect.KVisibility
import kotlin.reflect.full.memberProperties

/**
 * A report, not a check: it prints the SDK record classes in connect-client that have no
 * hand-written adapter (the reflective fallback handles them), and the SDK property names that the
 * TS record interfaces do not declare. Run it after a connect-client bump.
 */
class SdkRecordCoverageReportTest {
  private val recordsPath = "androidx/health/connect/client/records/"

  /** Every concrete Record class in the connect-client jar, sorted by name. */
  private fun sdkRecordClasses(): List<Class<*>> {
    val location = File(Record::class.java.protectionDomain.codeSource.location.toURI())
    val names = if (location.isDirectory) {
      File(location, recordsPath).list()!!.toList()
    } else {
      JarFile(location).use { jar ->
        jar.entries().toList().map { it.name }.filter { it.startsWith(recordsPath) }.map { it.removePrefix(recordsPath) }
      }
    }
    return names
      .filter { it.endsWith("Record.class") && !it.contains('/') && !it.contains('$') }
      .sorted()
      .map { Class.forName("androidx.health.connect.client.records." + it.removeSuffix(".class")) }
      .filter { Record::class.java.isAssignableFrom(it) && !it.isInterface && !Modifier.isAbstract(it.modifiers) }
  }

  /** Field names per TS interface, with the fields of the interfaces it extends. */
  private fun tsFields(): Map<String, Set<String>> {
    val source = File("../src/types/records.types.ts").readText() + File("../src/types/base.types.ts").readText()
    val interfaces = Regex("""interface (\w+)(?: extends (\w+))? \{([^}]*)\}""").findAll(source).associate {
      it.groupValues[1] to (it.groupValues[2] to Regex("""^\s*(\w+)\??:""", RegexOption.MULTILINE)
        .findAll(it.groupValues[3]).map { field -> field.groupValues[1] }.toSet())
    }
    fun fields(name: String): Set<String> {
      val (parent, own) = interfaces[name] ?: return emptySet()
      return own + if (parent.isEmpty()) emptySet() else fields(parent)
    }
    return interfaces.keys.associateWith { fields(it) }
  }

  @Test
  fun reportSdkRecordCoverage() {
    val classes = sdkRecordClasses()
    assertTrue("no SDK record classes found", classes.size >= 40)

    val withoutAdapter = classes.filter { recordAdaptersBySdkClass[it.kotlin] == null }
    println("SDK record classes: ${classes.size}")
    println("Without a hand-written adapter (reflective fallback): ${withoutAdapter.map { it.simpleName }}")
    withoutAdapter.forEach {
      assertTrue("${it.simpleName} has no fallback", ReflectiveRecordAdapter.forClass(it) != null)
    }

    val ts = tsFields()
    for (k in classes) {
      val sdkProperties = k.kotlin.memberProperties.filter { it.visibility == KVisibility.PUBLIC }.map { it.name }.sorted()
      val declared = ts[k.simpleName]
      if (declared == null) {
        println("TS gap ${k.simpleName}: no TS interface")
        continue
      }
      val missing = sdkProperties - declared - "metadata"
      if (missing.isNotEmpty()) {
        println("TS gap ${k.simpleName}: $missing")
      }
    }
  }
}
