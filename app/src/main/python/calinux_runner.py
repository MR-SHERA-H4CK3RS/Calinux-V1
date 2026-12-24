
import contextlib
import io
import os
import runpy
import sys
import traceback


def run_script(path):
    output = io.StringIO()
    old_dir = os.getcwd()
    old_argv = sys.argv[:]

    try:
        path = os.path.abspath(path)

        if not os.path.isfile(path):
            return "Python: file not found: " + path

        os.chdir(os.path.dirname(path))
        sys.argv = [path]

        with contextlib.redirect_stdout(output):
            with contextlib.redirect_stderr(output):
                runpy.run_path(path, run_name="__main__")

    except SystemExit as error:
        if error.code not in (None, 0):
            print("Script exited:", error.code, file=output)

    except Exception:
        traceback.print_exc(file=output)

    finally:
        os.chdir(old_dir)
        sys.argv = old_argv

    result = output.getvalue()
    return result if result else "Program finished (no output)."
