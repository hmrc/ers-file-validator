/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package config

import org.mockito.Mockito.when
import org.scalatest.matchers.must.Matchers.mustBe
import org.scalatest.wordspec.AnyWordSpecLike
import org.scalatestplus.mockito.MockitoSugar.mock
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Configuration
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig
import utils.FeatureDate

import java.time.{Clock, LocalDate, ZoneId}
import scala.concurrent.duration.DurationInt

class ApplicationConfigSpec extends AnyWordSpecLike with GuiceOneAppPerSuite {

  private val appConfig: ApplicationConfig = app.injector.instanceOf[ApplicationConfig]
  val baseConfig: Configuration            = app.injector.instanceOf[Configuration]
  val servicesConfig: ServicesConfig       = mock[ServicesConfig]
  private val zone                         = ZoneId.of("Europe/London")

  val clock: Clock = mock[Clock]
  when(clock.getZone).thenReturn(zone)

  "ApplicationConfig" when {

    "using the default application config" should {
      "return the correct values" in {
        appConfig.appName                      mustBe "ers-file-validator"
        appConfig.ersTimeOut                   mustBe 70.seconds
        appConfig.maxNumberOfRowsPerSubmission mustBe 10000
        appConfig.splitLargeSchemes            mustBe true
        appConfig.submissionsUrl               mustBe "http://localhost:9292"
        appConfig.validationChunkSize          mustBe 25000
        appConfig.uploadFileSizeLimit          mustBe 104857600
        appConfig.mongoTTLInSeconds            mustBe 3600
      }

      "fall back to the default values for useV4andV5Scheme and useV6andV7Scheme when values are missing" in {
        val stripped    = Configuration(
          baseConfig.underlying
            .withoutPath("microservice.services.features.dates.use-V6-and-V7-enabled-from")
        )
        val config      = new ApplicationConfig(new ServicesConfig(stripped))
        val defaultDate = LocalDate.parse("2027-02-01")
        config.useV6andV7Scheme mustBe !LocalDate.now(ZoneId.of("Europe/London")).isBefore(defaultDate)
      }

      "return the correct feature date using system clock" in {
        val enabledFrom = LocalDate.parse(
          app.injector
            .instanceOf[ServicesConfig]
            .getString("microservice.services.features.dates.use-V6-and-V7-enabled-from")
        )
        appConfig.useV6andV7Scheme mustBe !LocalDate.now(ZoneId.of("Europe/London")).isBefore(enabledFrom)

      }

      "useV6andV7SchemeEnabledFrom" should {

        val testConfig                       =
          Configuration("microservice.services.features.dates.use-V6-and-V7-enabled-from" -> "2027-02-01")
        val dateAppConfig: ApplicationConfig = new ApplicationConfig(new ServicesConfig(testConfig)) {
          override protected def featureDate: FeatureDate = FeatureDate(clock)
        }

        "be enabled within the configured date range" in {
          // before start date
          when(clock.instant()).thenReturn(LocalDate.parse("2027-01-31").atStartOfDay(zone).toInstant)
          dateAppConfig.useV6andV7Scheme mustBe false

          // on the start date
          when(clock.instant()).thenReturn(LocalDate.parse("2027-02-01").atStartOfDay(zone).toInstant)
          dateAppConfig.useV6andV7Scheme mustBe true

          // after the start date
          when(clock.instant()).thenReturn(LocalDate.parse("2027-02-02").atStartOfDay(zone).toInstant)
          dateAppConfig.useV6andV7Scheme mustBe true
        }
      }
    }

  }

}
