package dev.krud.shapeshift.spring

import dev.krud.shapeshift.ShapeShift
import dev.krud.shapeshift.ShapeShiftBuilder
import dev.krud.shapeshift.resolver.annotation.DefaultMappingTarget
import dev.krud.shapeshift.resolver.annotation.MappedField
import org.junit.jupiter.api.Test
import org.springframework.boot.WebApplicationType
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import strikt.api.expectThat
import strikt.assertions.contains
import strikt.assertions.isEqualTo
import strikt.assertions.isSameInstanceAs
import strikt.assertions.isTrue

/**
 * [ShapeShiftAutoConfiguration] as Spring Boot runs it: found through auto-configuration discovery, backing off for an
 * application's own [ShapeShift], applying customizers, and registering transformer and decorator beans with the
 * types resolved from their generic signatures.
 */
class ShapeShiftAutoConfigurationTest {
    private val runner = ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ShapeShiftAutoConfiguration::class.java))

    @Test
    fun `Spring Boot discovers the auto-configuration on its own`() {
        SpringApplicationBuilder(DiscoveryApp::class.java)
            .web(WebApplicationType.NONE)
            .run()
            .use { context ->
                expectThat(context.getBeanNamesForType(ShapeShift::class.java).size).isEqualTo(1)
                expectThat(context.containsBean(ShapeShiftAutoConfiguration::class.java.name)).isTrue()
            }
    }

    @Test
    fun `creates a ShapeShift bean`() {
        runner.run { context ->
            expectThat(context.getBeansOfType(ShapeShift::class.java).size).isEqualTo(1)
        }
    }

    @Test
    fun `backs off when the application defines its own ShapeShift`() {
        runner.withUserConfiguration(OwnShapeShiftConfiguration::class.java).run { context ->
            expectThat(context.getBean(ShapeShift::class.java)).isSameInstanceAs(OwnShapeShiftConfiguration.OWN)
        }
    }

    @Test
    fun `applies every ShapeShiftBuilderCustomizer bean`() {
        runner.withUserConfiguration(CustomizerConfiguration::class.java).run { context ->
            context.getBean(ShapeShift::class.java)
            expectThat(context.getBean(RecordingCustomizer::class.java).called).isTrue()
        }
    }

    @Test
    fun `registers a transformer bean with the types from its generic signature`() {
        runner.withUserConfiguration(TestConfiguration::class.java).run { context ->
            val registration = context.getBean(ShapeShift::class.java).transformerRegistrations
                .first { it.transformer === context.getBean(ExampleTransformer::class.java) }
            expectThat(registration.fromClazz).isEqualTo(String::class.java)
            expectThat(registration.toClazz).isEqualTo(String::class.java)
        }
    }

    @Test
    fun `registers a decorator bean with the types from its generic signature`() {
        runner.withUserConfiguration(TestConfiguration::class.java).run { context ->
            val registration = context.getBean(ShapeShift::class.java).decoratorRegistrations
                .first { it.decorator === context.getBean(ExampleDecorator::class.java) }
            expectThat(registration.fromClazz).isEqualTo(ExampleClass::class.java)
            expectThat(registration.toClazz).isEqualTo(SecondExampleClass::class.java)
        }
    }

    @Test
    fun `the ShapeShift bean maps with annotations`() {
        runner.run { context ->
            val result = context.getBean(ShapeShift::class.java).map(Source("x"), Target::class.java)
            expectThat(result.name).isEqualTo("x")
        }
    }

    @Test
    fun `the customizer beans are part of the auto-configuration`() {
        runner.run { context ->
            expectThat(context.getBeanNamesForType(ShapeShiftBuilderCustomizer::class.java).toList())
                .contains("shapeShiftTransformerCustomizer", "shapeShiftDecoratorCustomizer")
        }
    }

    @Configuration
    @EnableAutoConfiguration
    class DiscoveryApp

    @Configuration
    class OwnShapeShiftConfiguration {
        @Bean
        fun shapeShift(): ShapeShift = OWN

        companion object {
            val OWN = ShapeShiftBuilder().build()
        }
    }

    class RecordingCustomizer : ShapeShiftBuilderCustomizer {
        var called = false
        override fun customize(builder: ShapeShiftBuilder) {
            called = true
        }
    }

    @Configuration
    class CustomizerConfiguration {
        @Bean
        fun recordingCustomizer() = RecordingCustomizer()
    }

    @DefaultMappingTarget(Target::class)
    class Source(@MappedField val name: String)

    class Target {
        var name: String? = null
    }
}
