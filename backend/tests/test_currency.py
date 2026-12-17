import pytest

from app.domain.currency import COUNTRIES, UnknownCountryError, currency_for, to_usd


def test_currency_is_derived_from_country():
    assert currency_for("IN") == "INR"
    assert currency_for("de") == "EUR"  # case-insensitive


def test_usd_is_identity():
    assert to_usd(100_000, "US") == 100_000


def test_converts_local_currency_to_usd():
    assert to_usd(1_000_000, "IN") == pytest.approx(12_000)


def test_unknown_country_raises():
    with pytest.raises(UnknownCountryError):
        currency_for("XX")


def test_every_country_has_positive_rate():
    assert all(c.usd_per_unit > 0 for c in COUNTRIES.values())
