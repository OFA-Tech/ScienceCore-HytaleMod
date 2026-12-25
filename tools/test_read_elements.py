"""Reads saved element pages: only the tags and the numbers, without the page's own sentences. No network."""
import contextlib
import io
import pathlib
import unittest
from unittest import mock

import read_elements

SAMPLES = pathlib.Path(__file__).parent / "samples"


def sample(name):
    return (SAMPLES / f"{name.lower()}.html").read_text(encoding="utf-8")


def read(number, name, text=None):
    return read_elements.parse(number, name, "page", text or sample(name))[:-2]


class ReadElementsTest(unittest.TestCase):

    def test_values_are_kept_as_the_page_writes_them(self):
        self.assertEqual(
            read(26, "Iron"), ["26", "Fe", "Iron", "55.8452", "7.874 g/cm\u00b3 at STP", "", "1811 K", "3134 K"])

    def test_a_gas_with_the_wrong_unit_names_the_right_one(self):
        self.assertEqual(
            read(7, "Nitrogen"), ["7", "N", "Nitrogen", "14.007", "1.2506 g/cm\u00b3 at STP", "g/L", "63.23 K", "77.355 K"])

    def test_a_missing_value_stays_empty(self):
        self.assertEqual(
            read(2, "Helium"), ["2", "He", "Helium", "4.002602", "0.000164 g/cm\u00b3 at STP", "", "", "4.222 K"])

    def test_a_predicted_range_is_kept_whole(self):
        self.assertEqual(
            read(106, "Seaborgium"), ["106", "Sg", "Seaborgium", "269", "23\u201324 g/cm\u00b3, predicted", "", "", ""])

    def test_the_page_of_another_element_is_refused(self):
        with self.assertRaisesRegex(SystemExit, "page is about Iron"):
            read(27, "Cobalt", sample("Iron"))

    def test_another_layout_is_refused(self):
        with self.assertRaisesRegex(SystemExit, "another layout: Density"):
            read(26, "Iron", sample("Iron").replace("Density", "Mass"))

    def test_the_table_has_what_the_samples_say(self):
        rows = [line.split("\t") for line in read_elements.TABLE.read_text(encoding="utf-8").splitlines()]
        for number, name in ((26, "Iron"), (7, "Nitrogen"), (2, "Helium"), (106, "Seaborgium")):
            self.assertEqual(rows[number][:-2], read(number, name))

    def shown(self, iron):
        """What the tool prints when Iron's page has this text and every other page says what the table says."""
        rows = [line.split("\t") for line in read_elements.TABLE.read_text(encoding="utf-8").splitlines()]

        def element(number, name):
            page = read_elements.BASE + name.lower()
            return read_elements.parse(number, name, page, iron) if name == "Iron" else rows[number]

        printed = io.StringIO()
        with mock.patch.object(read_elements, "element", element), \
                mock.patch.object(read_elements.sys, "argv", ["read_elements.py"]), \
                contextlib.redirect_stdout(printed):
            read_elements.main()
        return printed.getvalue().splitlines()

    def test_a_changed_value_is_shown_with_the_old_and_the_new_one(self):
        changed = sample("Iron").replace("1811", "1812")
        self.assertNotEqual(changed, sample("Iron"))
        self.assertEqual(self.shown(changed), [
            "Iron, melting_point: 1811 K -> 1812 K",
            "118 pages read, 1 values differ"])

    def test_no_value_is_shown_when_nothing_changed(self):
        self.assertEqual(self.shown(sample("Iron")), ["118 pages read, 0 values differ"])


if __name__ == "__main__":
    unittest.main()