# Change Log

## Unreleased

- Multipart encoding headers now support Header Objects and references. The
  deprecated `EncodingProperty.getHeaders()` overloads return snapshots. Use
  `setHeaderObject` and `removeHeader` to change entries in the model.

## [2.5.1](https://github.com/networknt/openapi-parser/tree/2.5.1) (2026-11-21)

**Commits:**

- upgrade to version 2.5.1 before release in 2.x branch ([02bf259](https://github.com/networknt/openapi-parser/commit/02bf2591aca7ab7c11097bfaefa870ae2e208b06)) (by Steve Hu)
- upgrade logback to 1.6.8 from 1.6.7 ([8dc9baa](https://github.com/networknt/openapi-parser/commit/8dc9baa6871134e450beaa1b16c645ef12eb1477)) (by Steve Hu)
- upgrade logback to 1.6.7 from 1.6.6 ([970c8c6](https://github.com/networknt/openapi-parser/commit/970c8c68ba9a45ea98db74dca75d2dd4966cb43f)) (by Steve Hu)
- upgrade maven-surefire to 3.6.1 from 3.6.0 ([09bcc30](https://github.com/networknt/openapi-parser/commit/09bcc300be9ba847cf374c0aa68cb90f9721cb50)) (by Steve Hu)
- upgrade to version 2.5.1-SNAPSHOT after release in 2.x branch ([20cb936](https://github.com/networknt/openapi-parser/commit/20cb936ae2871469c0fa268fd66fe55af9f28957)) (by Steve Hu)

## [2.5.0](https://github.com/networknt/openapi-parser/tree/2.5.0) (2026-11-04)

**Commits:**

- upgrade to version 2.5.0 before release in 2.x branch ([ab0f476](https://github.com/networknt/openapi-parser/commit/ab0f4761f6d08489dad2bbaf98e86485db688d3c)) (by Steve Hu)
- upgrade to version 2.5.0-SNAPSHOT after release in 2.x branch ([36230db](https://github.com/networknt/openapi-parser/commit/36230db2286e19e950857b776d2a72f42775d0b9)) (by Steve Hu)
- upgrade jackson to 2.22.4 from 2.22.3 ([e99bb61](https://github.com/networknt/openapi-parser/commit/e99bb61d3e5bebc97638859125104659581d1b56)) (by Steve Hu)
- upgrade logback to 1.6.6 from 1.6.5 ([5cc54cd](https://github.com/networknt/openapi-parser/commit/5cc54cd06f9c1a0c7a8901e83f4fd127c8e86a4e)) (by Steve Hu)
- Backport offline OpenAPI example tests to 2.x (#82) ([a75c6e5](https://github.com/networknt/openapi-parser/commit/a75c6e553a62b52871cc79a5df2bda12e22ab0b0)) (by Steve Hu)
- Fix base path rewriting at URL segment boundaries (#78) ([71fd1bd](https://github.com/networknt/openapi-parser/commit/71fd1bd504482284bec4caa36a988a25f349aa97)) (by Steve Hu)
- upgrade to version 2.4.2-SNAPSHOT after release in master branch ([ef82a35](https://github.com/networknt/openapi-parser/commit/ef82a35ee77dc26be28337b09990c97f75ac4bee)) (by Steve Hu)

## [2.4.1](https://github.com/networknt/openapi-parser/tree/2.4.1) (2026-10-11)

**Commits:**

- upgrade to version 2.4.1 before release in master branch ([ed78857](https://github.com/networknt/openapi-parser/commit/ed7885754e7091caf7f7ec1296527a7f404db2a1)) (by Steve Hu)
- upgrade maven-gpg to 3.2.8 from 3.2.7 ([4ef75bd](https://github.com/networknt/openapi-parser/commit/4ef75bd63ab1f562aa208395546b748b70ad1e8b)) (by Steve Hu)
- build: upgrade JUnit to 6.1.3 ([ed190fc](https://github.com/networknt/openapi-parser/commit/ed190fc8ca4ddd36e428bd435daefca18c8d953e)) (by Steve Hu)
- upgrade logback to 1.6.5 from 1.6.3 ([279a696](https://github.com/networknt/openapi-parser/commit/279a69665064e34bde0c9819cddd974c9bbe3af5)) (by Steve Hu)
- upgrade to version 2.4.1-SNAPSHOT after release in master branch ([a1ff865](https://github.com/networknt/openapi-parser/commit/a1ff86556b469431133bc7e01d87c82d3f5217e6)) (by Steve Hu)

## [2.4.0](https://github.com/networknt/openapi-parser/tree/2.4.0) (2026-10-07)

**Commits:**

- upgrade to version 2.4.0 before release in master branch ([f6da2cd](https://github.com/networknt/openapi-parser/commit/f6da2cddaf0ec2588637bb3586a68b07de3ebd9c)) (by Steve Hu)
- upgrade maven-javadoc to 3.12.0 from 3.4.1 ([ff7cafd](https://github.com/networknt/openapi-parser/commit/ff7cafda325b533fb6983f19c7ebd10fac579ab6)) (by Steve Hu)
- upgrade slf4j to 2.0.20 from 2.0.19 ([a5a5b34](https://github.com/networknt/openapi-parser/commit/a5a5b34b262414809f69734e253f5889b8616ae4)) (by Steve Hu)
- upgrade jackson to 2.22.3 from 2.22.1 ([ecdc9ce](https://github.com/networknt/openapi-parser/commit/ecdc9ce94d806075c2e2071cf65e46f37628818b)) (by Steve Hu)
- upgrade to version 2.3.8-SNAPSHOT after release in master branch ([1121815](https://github.com/networknt/openapi-parser/commit/11218156eb9733567ec794f132b35f80724f75a9)) (by Steve Hu)
- upgrade slf4j to 2.0.19 from 2.0.17 ([128491e](https://github.com/networknt/openapi-parser/commit/128491eef9ea8040aa8541518fafe5cbfaca51bb)) (by Steve Hu)
- upgrade maven-surefire to 3.6.0 ([f090ba5](https://github.com/networknt/openapi-parser/commit/f090ba5209a7b14d0d920dd6fe16fb76ca394a5a)) (by Steve Hu)
- upgrade logback to 1.6.3 from 1.5.37 ([f7c9234](https://github.com/networknt/openapi-parser/commit/f7c9234e71aa49799bbe1bed3880d797d1183195)) (by Steve Hu)
- Remove obsolete javadoc-packagelist-maven-plugin workaround ([8d27648](https://github.com/networknt/openapi-parser/commit/8d27648b861eb433c70cc7fae5a6327d54403b9a)) (by Steve Hu)
- upgrade central-publishing-maven to 0.11.0 from 0.7.0 ([63b8722](https://github.com/networknt/openapi-parser/commit/63b8722a7ebb20268b0771157a9c3cb48aef4e83)) (by Steve Hu)
- fixes #77 fix unstable upstream dependencies for specs ([d24768d](https://github.com/networknt/openapi-parser/commit/d24768d5a5656a1d13ab386402bbd6ffbd4cb429)) (by Steve Hu)
- upgrade to version 2.3.8-SNAPSHOT after release in master branch ([898a9db](https://github.com/networknt/openapi-parser/commit/898a9dbe4b34b9c4ab3888e7b54c6ca0e0cad711)) (by Steve Hu)

## [2.3.7](https://github.com/networknt/openapi-parser/tree/2.3.7) (2026-08-12)


**Merged pull requests:**


## [2.3.6](https://github.com/networknt/openapi-parser/tree/2.3.6) (2026-08-05)


**Merged pull requests:**


## [2.3.5](https://github.com/networknt/openapi-parser/tree/2.3.5) (2026-07-29)


**Merged pull requests:**




## [2.3.4](https://github.com/networknt/openapi-parser/tree/2.3.4) (2026-05-05)


**Merged pull requests:**




## [2.3.3](https://github.com/networknt/openapi-parser/tree/2.3.3) (2026-02-19)


**Merged pull requests:**




## [2.3.2](https://github.com/networknt/openapi-parser/tree/2.3.2) (2026-02-02)


**Merged pull requests:**




## [2.3.1](https://github.com/networknt/openapi-parser/tree/2.3.1) (2025-09-19)


**Merged pull requests:**




## [2.3.0](https://github.com/networknt/openapi-parser/tree/2.3.0) (2025-06-25)


**Merged pull requests:**




## [2.2.2](https://github.com/networknt/openapi-parser/tree/2.2.2) (2025-06-05)


**Merged pull requests:**


- fixes \#69 update url of github api url for tests [\#70](https://github.com/networknt/openapi-parser/pull/70) ([stevehu](https://github.com/stevehu))


## [2.2.1](https://github.com/networknt/openapi-parser/tree/2.2.1) (2025-03-22)


**Merged pull requests:**


- fixes \#67 remove the email validator dependency [\#68](https://github.com/networknt/openapi-parser/pull/68) ([stevehu](https://github.com/stevehu))
- Change E-Mail validator to "com.sanctionco.jmail:jmail" (issue https://github.com/networknt/openapi-parser/issues/64) [\#65](https://github.com/networknt/openapi-parser/pull/65) ([AndreasALoew](https://github.com/AndreasALoew))


## [2.2.0](https://github.com/networknt/openapi-parser/tree/2.2.0) (2025-02-12)


**Merged pull requests:**




## [2.1.37](https://github.com/networknt/openapi-parser/tree/2.1.37) (2024-09-20)


**Merged pull requests:**


## [2.1.36](https://github.com/networknt/openapi-parser/tree/2.1.36) (2024-08-27)


**Merged pull requests:**


## [2.1.35](https://github.com/networknt/openapi-parser/tree/2.1.35) (2024-08-17)


**Merged pull requests:**


- Fix \#54 support unevaluatedProperties [\#55](https://github.com/networknt/openapi-parser/pull/55) ([david0](https://github.com/david0))
## [2.1.34](https://github.com/networknt/openapi-parser/tree/2.1.34) (2024-06-22)


**Merged pull requests:**


- fixes \#52 Fix the parseTest.yaml in the right position to remove the … [\#53](https://github.com/networknt/openapi-parser/pull/53) ([stevehu](https://github.com/stevehu))
- fixes \#50 add pre-commit hook configuration [\#51](https://github.com/networknt/openapi-parser/pull/51) ([stevehu](https://github.com/stevehu))
- fixes \#48 fix javadoc issue for the merge [\#49](https://github.com/networknt/openapi-parser/pull/49) ([stevehu](https://github.com/stevehu))
- Bump guava from 29.0-jre to 32.0.0-jre [\#44](https://github.com/networknt/openapi-parser/pull/44) ([dependabot](https://github.com/apps/dependabot))
- fixes \#46 update openapi and inject merge to return inject if openapi… [\#47](https://github.com/networknt/openapi-parser/pull/47) ([stevehu](https://github.com/stevehu))


## [2.1.33](https://github.com/networknt/openapi-parser/tree/2.1.33) (2024-03-31)


**Merged pull requests:**




## [2.1.32](https://github.com/networknt/openapi-parser/tree/2.1.32) (2024-02-27)


**Merged pull requests:**




## [2.1.31](https://github.com/networknt/openapi-parser/tree/2.1.31) (2024-01-16)


**Merged pull requests:**




## [2.1.30](https://github.com/networknt/openapi-parser/tree/2.1.30) (2023-11-21)


**Merged pull requests:**




## [2.1.29](https://github.com/networknt/openapi-parser/tree/2.1.29) (2023-11-19)


**Merged pull requests:**




## [2.1.28](https://github.com/networknt/openapi-parser/tree/2.1.28) (2023-10-24)


**Merged pull requests:**




## [2.1.27](https://github.com/networknt/openapi-parser/tree/2.1.27) (2023-10-04)


**Merged pull requests:**




## [2.1.26](https://github.com/networknt/openapi-parser/tree/2.1.26) (2023-08-17)


**Merged pull requests:**


## [2.1.25](https://github.com/networknt/openapi-parser/tree/2.1.25) (2023-08-08)


**Merged pull requests:**




## [2.1.24](https://github.com/networknt/openapi-parser/tree/2.1.24) (2023-08-07)


**Merged pull requests:**




## [2.1.23](https://github.com/networknt/openapi-parser/tree/2.1.23) (2023-07-11)


**Merged pull requests:**




## [2.1.22](https://github.com/networknt/openapi-parser/tree/2.1.22) (2023-06-22)


**Merged pull requests:**




## [2.1.21](https://github.com/networknt/openapi-parser/tree/2.1.21) (2023-06-22)


**Merged pull requests:**




## [2.1.20](https://github.com/networknt/openapi-parser/tree/2.1.20) (2023-06-17)


**Merged pull requests:**


## [2.1.19](https://github.com/networknt/openapi-parser/tree/2.1.19) (2023-06-05)


**Merged pull requests:**




## [2.1.18](https://github.com/networknt/openapi-parser/tree/2.1.18) (2023-05-06)


**Merged pull requests:**




## [2.1.17](https://github.com/networknt/openapi-parser/tree/2.1.17) (2023-05-05)


**Merged pull requests:**


## [2.1.16](https://github.com/networknt/openapi-parser/tree/2.1.16) (2023-04-28)


**Merged pull requests:**




## [2.1.15](https://github.com/networknt/openapi-parser/tree/2.1.15) (2023-04-19)


**Merged pull requests:**


## [2.1.14](https://github.com/networknt/openapi-parser/tree/2.1.14) (2023-04-19)


**Merged pull requests:**




## [2.1.13](https://github.com/networknt/openapi-parser/tree/2.1.13) (2023-04-19)


**Merged pull requests:**


## [2.1.12](https://github.com/networknt/openapi-parser/tree/2.1.12) (2023-04-14)


**Merged pull requests:**




## [2.1.11](https://github.com/networknt/openapi-parser/tree/2.1.11) (2023-04-10)


**Merged pull requests:**


## [2.1.10](https://github.com/networknt/openapi-parser/tree/2.1.10) (2023-04-06)


**Merged pull requests:**


## [2.1.9](https://github.com/networknt/openapi-parser/tree/2.1.9) (2023-03-30)


**Merged pull requests:**




## [2.1.8](https://github.com/networknt/openapi-parser/tree/2.1.8) (2023-03-06)


**Merged pull requests:**


## [2.1.7](https://github.com/networknt/openapi-parser/tree/2.1.7) (2023-02-14)


**Merged pull requests:**




## [2.1.6](https://github.com/networknt/openapi-parser/tree/2.1.6) (2023-02-06)


**Merged pull requests:**


## [2.1.5](https://github.com/networknt/openapi-parser/tree/2.1.5) (2023-01-04)


**Merged pull requests:**


## [2.1.4](https://github.com/networknt/openapi-parser/tree/2.1.4) (2022-11-30)


**Merged pull requests:**


## [2.1.3](https://github.com/networknt/openapi-parser/tree/2.1.3) (2022-11-10)


**Merged pull requests:**


## [2.1.2](https://github.com/networknt/openapi-parser/tree/2.1.2) (2022-10-22)


**Merged pull requests:**


- fixes \#39 handle multiple schemas to support multiple specs in light-… [\#41](https://github.com/networknt/openapi-parser/pull/41) ([stevehu](https://github.com/stevehu))
## [2.1.1](https://github.com/networknt/openapi-parser/tree/2.1.1) (2022-04-26)


**Merged pull requests:**


## [2.1.0](https://github.com/networknt/openapi-parser/tree/2.1.0) (2022-02-27)


**Merged pull requests:**


- fixes \#36 add a new method to reset the specification for the light-p… [\#37](https://github.com/networknt/openapi-parser/pull/37) ([stevehu](https://github.com/stevehu))
- fixes \#34 move the openapi-helper from light-rest-4j to this repo for… [\#35](https://github.com/networknt/openapi-parser/pull/35) ([stevehu](https://github.com/stevehu))


## [2.0.32](https://github.com/networknt/openapi-parser/tree/2.0.32) (2021-10-19)


**Merged pull requests:**




## [2.0.31](https://github.com/networknt/openapi-parser/tree/2.0.31) (2021-09-22)


**Merged pull requests:**


## [2.0.30](https://github.com/networknt/openapi-parser/tree/2.0.30) (2021-08-23)


**Merged pull requests:**


## [2.0.29](https://github.com/networknt/openapi-parser/tree/2.0.29) (2021-07-25)


**Merged pull requests:**




## [2.0.28](https://github.com/networknt/openapi-parser/tree/2.0.28) (2021-06-27)


**Merged pull requests:**


## [2.0.27](https://github.com/networknt/openapi-parser/tree/2.0.27) (2021-05-25)


**Merged pull requests:**


- fixes \#32 remove the generated annotation to eliminate javax.annotati… [\#33](https://github.com/networknt/openapi-parser/pull/33) ([stevehu](https://github.com/stevehu))
## [2.0.26](https://github.com/networknt/openapi-parser/tree/2.0.26) (2021-04-27)


**Merged pull requests:**


- fixes \#30 update github OAI/OpenAPI-specification repo from master to… [\#31](https://github.com/networknt/openapi-parser/pull/31) ([stevehu](https://github.com/stevehu))
- Bump guava from 26.0-jre to 29.0-jre [\#29](https://github.com/networknt/openapi-parser/pull/29) ([dependabot](https://github.com/apps/dependabot))
## [2.0.25](https://github.com/networknt/openapi-parser/tree/2.0.25) (2021-03-28)


**Merged pull requests:**




## [2.0.24](https://github.com/networknt/openapi-parser/tree/2.0.24) (2021-02-24)


**Merged pull requests:**


- Bump version.jackson from 2.10.4 to 2.12.1 [\#28](https://github.com/networknt/openapi-parser/pull/28) ([dependabot](https://github.com/apps/dependabot))
## [2.0.23](https://github.com/networknt/openapi-parser/tree/2.0.23) (2021-01-29)


**Merged pull requests:**


## [2.0.22](https://github.com/networknt/openapi-parser/tree/2.0.22) (2020-12-22)


**Merged pull requests:**


- fixes \#26 update pom.xml to remove the dependency for light-4j servic… [\#27](https://github.com/networknt/openapi-parser/pull/27) ([stevehu](https://github.com/stevehu))


## [2.0.21](https://github.com/networknt/openapi-parser/tree/2.0.21) (2020-11-25)


**Merged pull requests:**




## [2.0.20](https://github.com/networknt/openapi-parser/tree/2.0.20) (2020-11-05)


**Merged pull requests:**


## [2.0.19](https://github.com/networknt/openapi-parser/tree/2.0.19) (2020-11-01)


**Merged pull requests:**


- Bump junit from 4.12 to 4.13.1 [\#25](https://github.com/networknt/openapi-parser/pull/25) ([dependabot](https://github.com/apps/dependabot))
## [2.0.18](https://github.com/networknt/openapi-parser/tree/2.0.18) (2020-10-01)


**Merged pull requests:**




## [2.0.17](https://github.com/networknt/openapi-parser/tree/2.0.17) (2020-08-28)


**Merged pull requests:**


## [2.0.16](https://github.com/networknt/openapi-parser/tree/2.0.16) (2020-08-01)


**Merged pull requests:**


## [2.0.15](https://github.com/networknt/openapi-parser/tree/2.0.15) (2020-07-01)


**Merged pull requests:**


- fixes \#23 remove the temporary version.jackson-databind in the pom.xml [\#24](https://github.com/networknt/openapi-parser/pull/24) ([stevehu](https://github.com/stevehu))
## [2.0.14](https://github.com/networknt/openapi-parser/tree/2.0.14) (2020-05-29)


**Merged pull requests:**


## [2.0.13](https://github.com/networknt/openapi-parser/tree/2.0.13) (2020-05-01)


**Merged pull requests:**


## [2.0.12](https://github.com/networknt/openapi-parser/tree/2.0.12) (2020-03-31)


**Merged pull requests:**


## [2.0.11](https://github.com/networknt/openapi-parser/tree/2.0.11) (2020-02-29)


**Merged pull requests:**


## [2.0.10](https://github.com/networknt/openapi-parser/tree/2.0.10) (2020-01-31)


**Merged pull requests:**




## [2.0.9](https://github.com/networknt/openapi-parser/tree/2.0.9) (2019-12-30)


**Merged pull requests:**


## [2.0.8](https://github.com/networknt/openapi-parser/tree/2.0.8) (2019-11-27)


**Merged pull requests:**


## [2.0.7](https://github.com/networknt/openapi-parser/tree/2.0.7) (2019-10-26)


**Merged pull requests:**


## [2.0.6](https://github.com/networknt/openapi-parser/tree/2.0.6) (2019-09-13)


**Merged pull requests:**


## [2.0.5](https://github.com/networknt/openapi-parser/tree/2.0.5) (2019-08-30)


**Merged pull requests:**




## [2.0.4](https://github.com/networknt/openapi-parser/tree/2.0.4) (2019-08-16)


**Merged pull requests:**


- fixes \#21 upgrade jackson-databind to 2.9.9.3 [\#22](https://github.com/networknt/openapi-parser/pull/22) ([stevehu](https://github.com/stevehu))
## [2.0.3](https://github.com/networknt/openapi-parser/tree/2.0.3) (2019-07-31)


**Merged pull requests:**




## [2.0.2](https://github.com/networknt/openapi-parser/tree/2.0.2) (2019-07-10)


**Merged pull requests:**


## [2.0.1](https://github.com/networknt/openapi-parser/tree/2.0.1) (2019-06-13)


**Merged pull requests:**


- fixes \#16 Add back the service dependency in the pom.xml [\#17](https://github.com/networknt/openapi-parser/pull/17) ([stevehu](https://github.com/stevehu))
- fixes \#14 add both release and snapshot repositories [\#15](https://github.com/networknt/openapi-parser/pull/15) ([stevehu](https://github.com/stevehu))
- fixes \#12 remove the json-overlay version to use light-4j version [\#13](https://github.com/networknt/openapi-parser/pull/13) ([stevehu](https://github.com/stevehu))
- fixes \#10 update license and readme [\#11](https://github.com/networknt/openapi-parser/pull/11) ([stevehu](https://github.com/stevehu))
- fixes \#7 put copyright and license in source code [\#8](https://github.com/networknt/openapi-parser/pull/8) ([stevehu](https://github.com/stevehu))
- fixes \#7 put copyright and license in source code [\#8](https://github.com/networknt/openapi-parser/pull/8) ([stevehu](https://github.com/stevehu))
## [1.5.32](https://github.com/networknt/openapi-parser/tree/1.5.32) (2019-03-19)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.31...1.5.32)

## [1.5.31](https://github.com/networknt/openapi-parser/tree/1.5.31) (2019-03-02)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.30...1.5.31)

## [1.5.30](https://github.com/networknt/openapi-parser/tree/1.5.30) (2019-02-21)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.29...1.5.30)

## [1.5.29](https://github.com/networknt/openapi-parser/tree/1.5.29) (2019-02-16)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.28...1.5.29)

## [1.5.28](https://github.com/networknt/openapi-parser/tree/1.5.28) (2019-01-13)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.27...1.5.28)

## [1.5.27](https://github.com/networknt/openapi-parser/tree/1.5.27) (2019-01-12)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/2.0.0-BETA2...1.5.27)

## [2.0.0-BETA2](https://github.com/networknt/openapi-parser/tree/2.0.0-BETA2) (2018-12-30)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.25...2.0.0-BETA2)

## [1.5.25](https://github.com/networknt/openapi-parser/tree/1.5.25) (2018-12-24)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.24...1.5.25)

## [1.5.24](https://github.com/networknt/openapi-parser/tree/1.5.24) (2018-12-15)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.23...1.5.24)

## [1.5.23](https://github.com/networknt/openapi-parser/tree/1.5.23) (2018-12-01)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.22...1.5.23)

## [1.5.22](https://github.com/networknt/openapi-parser/tree/1.5.22) (2018-11-10)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.21...1.5.22)

## [1.5.21](https://github.com/networknt/openapi-parser/tree/1.5.21) (2018-10-26)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.20...1.5.21)

## [1.5.20](https://github.com/networknt/openapi-parser/tree/1.5.20) (2018-09-22)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.19...1.5.20)

## [1.5.19](https://github.com/networknt/openapi-parser/tree/1.5.19) (2018-09-22)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.18...1.5.19)

**Closed issues:**

- ZEN-4409 Fix NPE thrown on any model with EncodingProperty element [\#6](https://github.com/networknt/openapi-parser/issues/6)
- sync with KaiZen parser [\#5](https://github.com/networknt/openapi-parser/issues/5)

## [1.5.18](https://github.com/networknt/openapi-parser/tree/1.5.18) (2018-08-16)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.17...1.5.18)

## [1.5.17](https://github.com/networknt/openapi-parser/tree/1.5.17) (2018-07-15)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.16...1.5.17)

## [1.5.16](https://github.com/networknt/openapi-parser/tree/1.5.16) (2018-07-05)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.15...1.5.16)

## [1.5.15](https://github.com/networknt/openapi-parser/tree/1.5.15) (2018-06-18)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.14...1.5.15)

## [1.5.14](https://github.com/networknt/openapi-parser/tree/1.5.14) (2018-05-19)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.13...1.5.14)

## [1.5.13](https://github.com/networknt/openapi-parser/tree/1.5.13) (2018-04-08)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.12...1.5.13)

## [1.5.12](https://github.com/networknt/openapi-parser/tree/1.5.12) (2018-04-08)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.11...1.5.12)

**Closed issues:**

- remove dependency of commons-lang3 [\#4](https://github.com/networknt/openapi-parser/issues/4)
- upgrade jackson to 2.9.5 and make dependencies explict [\#3](https://github.com/networknt/openapi-parser/issues/3)

## [1.5.11](https://github.com/networknt/openapi-parser/tree/1.5.11) (2018-03-31)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.10...1.5.11)

## [1.5.10](https://github.com/networknt/openapi-parser/tree/1.5.10) (2018-03-02)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.9...1.5.10)

## [1.5.9](https://github.com/networknt/openapi-parser/tree/1.5.9) (2018-02-21)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.8...1.5.9)

## [1.5.8](https://github.com/networknt/openapi-parser/tree/1.5.8) (2018-02-03)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.7...1.5.8)

## [1.5.7](https://github.com/networknt/openapi-parser/tree/1.5.7) (2018-01-09)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.6...1.5.7)

## [1.5.6](https://github.com/networknt/openapi-parser/tree/1.5.6) (2017-12-28)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/1.5.4...1.5.6)

**Closed issues:**

- Fix the maven warning [\#2](https://github.com/networknt/openapi-parser/issues/2)

## [1.5.4](https://github.com/networknt/openapi-parser/tree/1.5.4) (2017-11-21)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/0.1.1...1.5.4)

**Closed issues:**

- Add Petstore OpenAPI 3.0 spec and test case [\#1](https://github.com/networknt/openapi-parser/issues/1)

## [0.1.1](https://github.com/networknt/openapi-parser/tree/0.1.1) (2017-11-20)
[Full Changelog](https://github.com/networknt/openapi-parser/compare/0.1.0...0.1.1)

## [0.1.0](https://github.com/networknt/openapi-parser/tree/0.1.0) (2017-11-20)


\* *This Change Log was automatically generated by [github_changelog_generator](https://github.com/skywinder/Github-Changelog-Generator)*
