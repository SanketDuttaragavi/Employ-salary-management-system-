"""Countries ACME operates in, their currencies and a static FX table.

Rates are deliberately static and dated (see docs/REQUIREMENTS.md): reports must be
reproducible and explainable, so we never call a live FX service.
"""

from dataclasses import dataclass

FX_RATES_AS_OF = "2026-12-01"


@dataclass(frozen=True)
class Country:
    code: str  # ISO 3166-1 alpha-2
    name: str
    currency: str  # ISO 4217
    usd_per_unit: float  # 1 unit of local currency in USD


COUNTRIES: dict[str, Country] = {
    c.code: c
    for c in (
        Country("US", "United States", "USD", 1.0),
        Country("GB", "United Kingdom", "GBP", 1.27),
        Country("DE", "Germany", "EUR", 1.08),
        Country("FR", "France", "EUR", 1.08),
        Country("NL", "Netherlands", "EUR", 1.08),
        Country("IN", "India", "INR", 0.012),
        Country("CA", "Canada", "CAD", 0.73),
        Country("AU", "Australia", "AUD", 0.66),
        Country("SG", "Singapore", "SGD", 0.74),
        Country("JP", "Japan", "JPY", 0.0067),
        Country("BR", "Brazil", "BRL", 0.20),
        Country("MX", "Mexico", "MXN", 0.058),
    )
}


class UnknownCountryError(ValueError):
    pass


def get_country(code: str) -> Country:
    try:
        return COUNTRIES[code.upper()]
    except KeyError as exc:
        raise UnknownCountryError(f"Unsupported country code: {code!r}") from exc


def currency_for(country_code: str) -> str:
    return get_country(country_code).currency


def to_usd(amount: float, country_code: str) -> float:
    """Convert an amount in the country's local currency to USD (unrounded)."""
    return amount * get_country(country_code).usd_per_unit
