

# проверка готовит приложение к тестам
setup: build-css
	./gradlew installDist

clean:
	./gradlew clean

build:
	./gradlew clean build

build-css:
	npm ci
	npm run build:css

start:
	npx --no concurrently --kill-others --names css,app \
		"npm run watch:css" \
		"APP_ENV=development ./gradlew run"

run:
	./gradlew run

test:
	./gradlew test

report:
	./gradlew jacocoTestReport
	# отчёт: build/reports/jacoco/test/html/index.html

test-coverage:
	./gradlew test jacocoTestCoverageVerification


lint:
	./gradlew spotlessCheck compileJava compileTestJava
	rumdl check .
	typos
	jactionlint

lint-fix:
	./gradlew spotlessApply


.PHONY: build