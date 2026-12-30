---
applyTo: "**/*.md"
---

# Markdown Style Rules

Markdown uses repository documentation conventions. Run `mvn spotless:apply` to apply Prettier
formatting. The 100-character prose width is a target, not a hard limit. Prettier does not format
Mermaid diagram syntax.

## Structure

- Use one top-level heading per document.
- Increase heading levels by one.
- Give sibling headings unique names.
- Use descriptive link text and valid relative or absolute links.
- Use an explicit language on every fenced code block.
- Keep table columns and list indentation consistent.
- End files with a newline. Use two trailing spaces only for intentional hard line breaks.
