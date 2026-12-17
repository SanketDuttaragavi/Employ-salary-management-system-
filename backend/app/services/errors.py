class ServiceError(Exception):
    """Base for business-rule errors; routers map subclasses to HTTP status codes."""


class NotFoundError(ServiceError):
    pass


class ConflictError(ServiceError):
    pass


class BusinessRuleError(ServiceError):
    pass
