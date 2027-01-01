# openapi-parser

A light-weight, fast OpenAPI 3.0 parser and validator with minimum third party dependencies.

[Stack Overflow](https://stackoverflow.com/questions/tagged/light-4j) |
[Google Group](https://groups.google.com/forum/#!forum/light-4j) |
[Gitter Chat](https://gitter.im/networknt/light-rest-4j) |
[Subreddit](https://www.reddit.com/r/lightapi/) |
[Youtube Channel](https://www.youtube.com/channel/UCHCRMWJVXw8iB7zKxF55Byw) |
[Documentation](https://doc.networknt.com/library/openapi-parser/) |
[Contribution Guide](https://doc.networknt.com/contribute/) |

It is based on the generated code from [KaiZen OpenAPI Parser](https://github.com/RepreZen/KaiZen-OpenApi-Parser) without
dependency on javaparser-core, guava, commons-cli, commons-io, javax.mail and guice.

### OpenAPI 3.1 schema types

For OpenAPI 3.1.x, a schema can declare a single type or a non-empty array of
distinct type names. Quote `'null'` in YAML so it remains a string.

```yaml
tag:
  type: [string, 'null']
```

Use `schema.getTypes()` to read either form as an ordered list. It returns an
empty list when the field is absent. The scalar getter `getType()` returns
Java `null` for arrays. Use `setType("string")` to write a scalar or
`setTypes(List.of("string", "null"))` to write an array. Serialization keeps
single-element arrays intact. For OpenAPI 3.0, keep using a scalar type and
`nullable: true`.

Existing implementations of `Schema` inherit a scalar-based `getTypes()`.
The default `setTypes(null)` clears the scalar. Override `setTypes` to store
arrays. The default throws `UnsupportedOperationException` for non-null lists
so a scalar-only implementation cannot silently discard array members.

This support is limited to schema type declarations. Other OpenAPI 3.1
features may still fail validation or be lost during serialization.

### Multipart encoding headers

Use `EncodingProperty.getHeaderObjects()` or `getHeaderObject(name)` to read
Header Objects, including resolved references. The map is a read-only view.
Use `setHeaderObject(name, header)` and `removeHeader(name)` to edit entries.
Validation reports unresolved references and checks schemas added after a
header is attached. Default serialization preserves references and explicitly
empty schemas.

A schema field stores a schema value independently of the source field.
Replacing or removing the source field after `setSchema` leaves the assigned
value intact. Fields in the same document may still share a schema object, so
editing that object can affect both fields. Assigning an inline schema across
documents embeds its local reference targets. An externally referenced schema
keeps its resolved document and fragment, including recursive references.

When copying an inline header between documents, the setter embeds local
reference targets and makes relative external references absolute. This also
works when the source only exists in memory. If a reference cannot be resolved
or a local cycle prevents expansion, the setter throws `IllegalArgumentException`
and leaves the destination entry unchanged. A header that is itself externally
referenced uses its resolved target when a source-local alias would otherwise
be interpreted in the destination. Embedding shared local targets can increase
the size of the copied header because each occurrence is serialized inline.

The original string getters and setters remain available and are deprecated.
`getHeaders()` and `getHeaders(boolean)` return snapshots with null values for
object entries. Legacy scalar strings still round-trip, but validation rejects
them because a multipart part header must be an object.

### Base path compatibility

OpenAPI path keys are relative to the first server URL. With server `/v1`, use
path key `/pets` to expose `/v1/pets` (endpoint `/v1/pets@get`). Earlier versions
also stripped the server prefix from specification keys, allowing a redundant
key `/v1/pets` to serve that same URL. That rewriting is removed: a key
`/v1/pets` now describes `/v1/v1/pets` with endpoint `/v1/v1/pets@get`.

Before upgrading, remove redundant server prefixes from path keys if the service
must keep its current URLs and endpoint identifiers. Review endpoint-based Lambda
mappings, security configuration, metrics and dashboards when intentionally
retaining repeated prefixes. A leading segment equal to the server prefix can
also be intentional, so the parser does not guess which form was intended.
Unprefixed request paths remain supported for compatibility.

Request-prefix strategies use a Caffeine cache with a maximum size of 64 after
maintenance; concurrent activity can temporarily exceed that size. Literal base
paths use string comparisons, while regex base paths use cached patterns.

### Jackson 3 migration

This development line uses Jackson 3 and the migrated json-overlay API.
Public parser and model constructors accepting `JsonNode` now use
`tools.jackson.databind` types. This is a source and binary incompatible change;
downstream users, including light-rest-4j, light-gateway, http-sidecar and
light-codegen, must migrate together. Project versions remain unchanged during
implementation; a next-major version and release decision is required before
publication.

YAML follows the Jackson 3 SnakeYAML Engine resolver. The spellings
`yes/no/on/off`, `True/TRUE/False/FALSE`, `Null/NULL`, `012`, `0b11`, `0x1F`,
`1_000` and `~` now produce strings. Use lowercase `true`, `false`, `null` and
ordinary decimal numbers without leading zeros for typed values. For example,
`required: True` and `deprecated: FALSE` yield null Boolean overlay values.
The validator reports type errors for parameter `required` and `deprecated`,
request-body `required`, and schema Boolean fields. Path parameters additionally
require `required: true`. Numeric keywords using noncanonical spellings report
type errors; normalize specifications before upgrading.
Enum and example values also retain these spellings as strings. Duplicate keys
remain last-wins. The parser reads only the first YAML document and ignores
subsequent documents.

Malformed input is wrapped in `OpenApiParserException`, including Jackson 3's
unchecked `JacksonException`. Empty and comment-only specifications are rejected
with `Spec document is empty`. File I/O error handling remains in place.

### License

The OpenAPI Parser is provided under the Eclipse Public License 1.0 following the parent [KaiZen OpenAPI Parser](https://github.com/RepreZen/KaiZen-OpenApi-Parser)

### Building against JSON Overlay

This branch uses `com.networknt:json-overlay:3.0.0-SNAPSHOT`. Older builds
under the same coordinate can fail in `ReferenceManager.getDocReference()`
when parsing in-memory documents without a base URL. The parser tests pass
with [json-overlay f80e391](https://github.com/networknt/json-overlay/commit/f80e391392969330c4675863d862caa476f33655)
on `master`.

For a local build, run `mvn install` in the matching JSON Overlay checkout,
then `mvn test` in this repository using the same local Maven repository.
Before releasing the parser, verify that the matching JSON Overlay artifact
is published and run `mvn -U test` with a fresh Maven repository so a locally
installed snapshot cannot mask a stale remote artifact.
