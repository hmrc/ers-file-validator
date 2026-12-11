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

package utils

import config.ApplicationConfig
import models.{ErsException, InvalidTaxYearException}
import uk.gov.hmrc.validator.SchemeVersion

import scala.util.{Failure, Success, Try}

object SchemeResolver {

  def getSchemeVersion(
    taxYear: String,
    appConfig: ApplicationConfig
  ): Either[ErsException, SchemeVersion] =
    Try(taxYear.split("/")(0).toInt >= 2023) match {
      case Success(submissionAfter2023: Boolean) =>

        val version = (appConfig.useV6andV7SchemeEnabledFrom, submissionAfter2023) match {
          case (false, true)  => SchemeVersion.V5
          case (true, true)   => SchemeVersion.V7
          case (true, false)  => SchemeVersion.V6
          case (false, false) => SchemeVersion.V4
        }
        Right(version)

      case Failure(_) =>
        Left(
          InvalidTaxYearException(
            "Invalid tax year format",
            s"Invalid tax year format or conversion error: $taxYear, expected format YYYY/YY"
          )
        )
    }

}
