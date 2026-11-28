import importlib.util
import pathlib
import unittest


def load_engine():
    path = (
        pathlib.Path(__file__).resolve().parents[2]
        / "main"
        / "assets"
        / "engine"
        / "clipit_engine.py"
    )
    spec = importlib.util.spec_from_file_location("clipit_engine", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


engine = load_engine()


class ClipItEngineTests(unittest.TestCase):
    def test_classify_errors(self):
        self.assertEqual(engine.classify("Sign in to confirm your age"), "auth")
        self.assertEqual(engine.classify("", status=16), "auth")
        self.assertEqual(engine.classify("Unsupported URL: https://x.invalid"), "unsupported")
        self.assertEqual(engine.classify("Connection timed out"), "network")
        self.assertEqual(engine.classify("Something unexpected happened"), "other")

    def test_host_helpers(self):
        self.assertEqual(engine.host_of("https://www.YouTube.com/watch?v=1"), "youtube.com")
        self.assertTrue(engine.host_matches("m.youtube.com", engine.YTDLP_HOSTS))
        self.assertFalse(engine.host_matches("notyoutube.com", engine.YTDLP_HOSTS))

    def test_quality_opts_and_audio_only(self):
        fmt, sort = engine.quality_opts({"quality": 720})
        self.assertEqual(fmt, "bv*+ba/b")
        self.assertEqual(sort[0], "res:720")

        fmt_audio, sort_audio = engine.quality_opts({"quality": -1})
        self.assertEqual(fmt_audio, "ba/b")
        self.assertIn("acodec:aac", sort_audio)

        params = engine.ytdl_params({"quality": -1})
        self.assertNotIn("merge_output_format", params)
        self.assertEqual(params["postprocessors"][0]["key"], "FFmpegExtractAudio")

    def test_gdl_meta_formatting(self):
        meta = engine.gdl_meta(
            {
                "category": "twitter",
                "title": "Hello\nworld",
                "author": {"nick": "Alice", "name": "alice_dev"},
                "tweet_url": "https://x.com/alice_dev/status/1",
            },
            "https://x.com/alice_dev/status/1",
        )
        self.assertEqual(meta["title"], "Hello world")
        self.assertEqual(meta["uploader"], "Alice (@alice_dev)")
        self.assertEqual(meta["uploader_url"], "https://x.com/alice_dev")


if __name__ == "__main__":
    unittest.main()
