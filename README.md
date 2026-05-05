# java-architect

Extracts a contract-style **architecture artefact** from a Java codebase. The
artefact is a tree of per-class XML files that captures *what* each class
does — signatures, contracts, invariants, dependencies, stereotypes, transactional
boundaries — without capturing *how* it does it.

It is designed to be the source of truth for **spec-driven, multi-agent
development** workflows: an `architect` agent edits the artefact; a `developer`
agent reads the artefact (plus the change diff) and writes Java; a CI gate
verifies the code conforms to the artefact.

This tool is the **bootstrap and verification half** of that workflow — it
mines the artefact out of existing code and re-derives it on every commit
to catch drift.

## What goes in the artefact

| Element | Source in Java | Confidence |
|---|---|---|
| `id`, `fqn`, `signature`, modifiers | AST | exact |
| `kind` (class / interface / enum / record / annotation) | AST | exact |
| `extends`, `implements` | AST | exact |
| `stereotype` | `@Service`, `@Repository`, `@RestController`, `@Entity`, …, plus naming heuristics for exceptions / DTOs / factories | exact when annotated |
| `tx` | `@Transactional(propagation=…)` | exact |
| `<depends>` | constructor parameters and `@Autowired` / `@Inject` fields | exact |
| `<intent>` | class Javadoc first sentence, or custom `@intent` tag | exact |
| `<invariant>` | custom `@invariant` Javadoc tag | exact when present |
| `<summary>` | method Javadoc first sentence | exact |
| `<pre>` | custom `@pre` tag, JSpecify `@NonNull`, Bean Validation (`@NotNull`, `@Size`, `@Min`, `@Pattern`, …) | exact |
| `<post>` | custom `@post` tag, `@return`, JSpecify `@NonNull` on return | exact |
| `<effects>` | custom `@effect` / `@effects` tag | exact |
| `<throws>` | `@throws` Javadoc + `throws` clause (merged) | exact |
| `<example>` | custom `@example` tag | exact |
| `api` (HTTP mapping) | `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`, `@RequestMapping` | exact |

Anything not present in source falls outside the artefact in this tool. The
architect can add `<intent>`, `<invariant>`, `<example>`, `<scenario>` etc.
manually after bootstrap; **assist** mode will not overwrite their work.

### Custom Javadoc tags the tool recognises

The architect can keep the source as the canonical place for prose by using
these custom tags. JavaParser handles them gracefully; tools like
`javadoc` ignore them unless registered.

| Tag | Lives on | Maps to |
|---|---|---|
| `@intent` | type | `<intent>` |
| `@invariant` | type | `<invariant>` |
| `@pre` | method | `<pre>` |
| `@post` | method | `<post>` |
| `@effect` / `@effects` | method | `<effects>` |
| `@example` | method | `<example>` |

## Modes

The tool has three subcommands; each fits a different point in the
architect/developer workflow.

### `bootstrap` — destructive, run once per project

Overwrites every arch file from current Java source. Used at project
onboarding (or per-package, by pointing `--src` at a subtree). The
architect reviews and enriches the output; from then on, this command
should **not** be run except deliberately, because it will destroy
architect-authored intent / invariants / examples.

```bash
java -jar java-architect.jar bootstrap \
    --src path/to/java/src \
    --out arch
```

### `assist` — additive, safe to run on every commit

Generates arch files **only for classes that don't already have one**.
Existing arch files (which may carry hand-edited contract prose) are
preserved. Use this whenever new Java classes have been added.

```bash
java -jar java-architect.jar assist \
    --src path/to/java/src \
    --out arch
```

### `verify` — read-only, CI gate

Re-derives the artefact in memory and compares to the committed `arch/`
tree. Reports drift on stderr and exits non-zero on any mismatch. Never
writes. Wire this into CI to catch developer-side changes that don't
match the architect's artefact.

```bash
java -jar java-architect.jar verify \
    --src path/to/java/src \
    --arch arch
```

What it currently checks:

- every Java class has a matching arch file (and vice versa)
- every operation id present in code is present in arch (and vice versa)
- the `signature` of each operation matches between code and arch

What it deliberately does **not** check:

- prose elements (`<intent>`, `<summary>`, etc.) — these are architect-owned
- examples and invariants — also architect-owned
- the body of throws/effects — only presence, not text

## Layout of the artefact

One file per class, mirroring the Java package tree:

```
arch/
  com/acme/billing/
    InvoiceService.arch.xml
    InvoiceRepository.arch.xml
    Invoice.arch.xml
```

Each file is a single `<class>` element validated by `arch.xsd`. Element
order inside `<class>` is fixed (intent → extends → implements → depends
→ invariant → operation) so diffs stay stable across regenerations.

## Identifiers

- Class:     `cls:<fqn>` — e.g. `cls:com.acme.billing.InvoiceService`
- Operation: `op:<fqn>#<name>(<paramTypes>)` — e.g. `op:com.acme.billing.InvoiceService#issue(Customer,LineItem[])`

Once written into an arch file the IDs are **sticky**. If a class is
renamed in code, drift will be reported as *delete one + add another* —
the architect should resolve this by hand-editing the arch file
(preserving the old id, updating `fqn`/`file`) rather than letting
bootstrap rewrite it. Automatic rename detection is a planned future
addition.

## Building

Requires JDK 17+ and Maven.

```bash
mvn -DskipTests package
# produces target/java-architect.jar (an executable shaded jar)
```

## Limitations and roadmap

- **No symbol resolution.** This tool currently runs without configuring
  JavaParser's `JavaSymbolSolver` — type references in `<extends>`,
  `<implements>`, and `<depends>` use the simple type name as written in
  source. Adding a `--classpath` option that wires up the SymbolSolver is
  the most useful next step for projects that need fully-qualified type
  references.
- **No effect inference from call sites.** Side effects (`<effects>`)
  currently come only from `@effect` Javadoc tags. A future pass will
  pattern-match calls to `*Repository.save`, `EventPublisher.publishEvent`,
  `RestTemplate` / `WebClient`, etc., and emit inferred effects with
  `confidence="inferred"`.
- **No tests-as-examples matching.** A future pass will match test
  methods to operations by name pattern and import their `@DisplayName`
  / Given-When-Then bodies as `<example>` entries with `confidence="auto"`.
- **No LLM enrichment.** For projects with sparse Javadoc, an optional
  pass that calls Claude / another LLM to draft missing `<intent>` and
  `<summary>` from method bodies (with `confidence="auto"`,
  `source="llm"`) is the obvious extension. Architect approves before
  the entries shed their `auto` confidence.
- **No automatic rename detection** in `verify`. Right now a rename
  shows up as a deletion plus an addition.
- **No Maven/Gradle plugin yet** — the CLI is the only entry point. A
  Maven mojo wrapping the CLI would let the tool see the resolved
  classpath natively.

## License

Internal tool. No license assigned.
