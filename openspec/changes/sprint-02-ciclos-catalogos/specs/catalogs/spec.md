# Capability Spec: Accounting Catalogs (Categories and Payment Methods)

## ADDED Requirements

### Requirement: Two-Level Category Hierarchy and Type Coherence
`Category` MUST enforce a maximum depth of 2 levels (Parent -> Child), `child.type == parent.type`, and immutability of `type` once the category has child categories or transactions.

#### Scenario: Creating a Third-Level Subcategory is Rejected
- **Given** a parent category `P` and a child subcategory `C`.
- **When** creating a category with `parentId = C.id`.
- **Then** both the domain use case and the database trigger reject the operation with `DomainError.CategoryDepthExceeded`.

#### Scenario: Cascade Soft Delete Respects Closed Cycles
- **Given** a parent category `P` with subcategory `C`.
- **When** `P` is soft-deleted (`status = 'DELETED'`).
- **Then** `P` and `C` are marked `DELETED` in the same transaction, budgets in `OPEN` cycles are marked `DELETED`, and budgets in `CLOSED` cycles remain untouched.

### Requirement: Payment Method Lifecycle
`PaymentMethod` MUST support `ACTIVE`, `INACTIVE`, and terminal `DELETED` statuses with optimistic locking (`version`) and audit logging.

#### Scenario: Soft-Deleting and Preventing Reactivation of Deleted Payment Method
- **Given** an `ACTIVE` payment method.
- **When** it is marked `DELETED` and a subsequent update attempts to set it back to `ACTIVE`.
- **Then** the reactivation fails with `DomainError.InvalidTransition`.
