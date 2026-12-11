package cms3_ext;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.google.gson.Gson;

@Controller
@RequestMapping("/admin/files")
public class Cms3FileManagerController {
	private static final Logger logger =
			LoggerFactory.getLogger(Cms3FileManagerController.class);
	private final Cms3FileManagerService fileManager;
	private final Gson gson = new Gson();

	@Autowired
	public Cms3FileManagerController(Cms3FileManagerService fileManager) {
		this.fileManager = fileManager;
	}

	@RequestMapping(method = RequestMethod.GET)
	public String page() {
		return "cms3-ext/files";
	}

	@ResponseBody
	@RequestMapping(value = "/tree", method = RequestMethod.GET,
			produces = "application/json")
	public String tree() throws IOException {
		return gson.toJson(fileManager.tree());
	}

	@ResponseBody
	@RequestMapping(value = "/content", method = RequestMethod.GET,
			produces = "application/json")
	public String content(@RequestParam("path") String path) throws IOException {
		return gson.toJson(fileManager.read(path));
	}

	@ResponseBody
	@RequestMapping(value = "/save", method = RequestMethod.POST,
			produces = "application/json")
	public String save(@RequestParam("path") String path,
			@RequestParam(value = "content", defaultValue = "") String content)
			throws IOException {
		fileManager.save(path, content);
		return message("Saved.");
	}

	@ResponseBody
	@RequestMapping(value = "/make-directory", method = RequestMethod.POST,
			produces = "application/json")
	public String makeDirectory(@RequestParam("path") String path) throws IOException {
		return gson.toJson(new PathResult(fileManager.makeDirectory(path)));
	}

	@ResponseBody
	@RequestMapping(value = "/make-file", method = RequestMethod.POST,
			produces = "application/json")
	public String makeFile(@RequestParam("path") String path) throws IOException {
		return gson.toJson(new PathResult(fileManager.makeFile(path)));
	}

	@ResponseBody
	@RequestMapping(value = "/head", method = RequestMethod.GET,
			produces = "application/json")
	public String head(@RequestParam("path") String path,
			@RequestParam(value = "lines", defaultValue = "50") int lines)
			throws IOException {
		return gson.toJson(new HeadResult(fileManager.head(path, lines)));
	}

	@ResponseBody
	@RequestMapping(value = "/size", method = RequestMethod.GET,
			produces = "application/json")
	public String size(@RequestParam("path") String path) throws IOException {
		return gson.toJson(new SizeResult(fileManager.size(path)));
	}

	@ResponseBody
	@RequestMapping(value = "/rename", method = RequestMethod.POST,
			produces = "application/json")
	public String rename(@RequestParam("path") String path,
			@RequestParam("name") String name) throws IOException {
		fileManager.rename(path, name);
		return message("Renamed.");
	}

	@ResponseBody
	@RequestMapping(value = "/delete", method = RequestMethod.POST,
			produces = "application/json")
	public String delete(@RequestParam("path") String path) throws IOException {
		fileManager.delete(path);
		return message("Deleted.");
	}

	@ResponseBody
	@RequestMapping(value = "/backup", method = RequestMethod.POST,
			produces = "application/json")
	public String backup() throws IOException {
		return gson.toJson(new BackupResult(fileManager.backup()));
	}

	@ResponseBody
	@RequestMapping(value = "/paste", method = RequestMethod.POST,
			produces = "application/json")
	public String paste(@RequestParam("source") String source,
			@RequestParam("destination") String destination,
			@RequestParam("move") boolean move,
			@RequestParam(value = "name", required = false) String name) throws IOException {
		String path = fileManager.paste(source, destination, move, name);
		return gson.toJson(new PasteResult(path));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	@ResponseBody
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public String invalidOperation(IllegalArgumentException exception) {
		return gson.toJson(new ErrorResult(exception.getMessage()));
	}

	@ExceptionHandler(IOException.class)
	@ResponseBody
	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	public String failedOperation(IOException exception) {
		logger.error("CMS file manager operation failed", exception);
		return gson.toJson(new ErrorResult("The filesystem operation failed."));
	}

	private String message(String value) {
		return gson.toJson(new MessageResult(value));
	}

	public static class MessageResult {
		public final String message;

		public MessageResult(String message) {
			this.message = message;
		}
	}

	public static class PathResult {
		public final String path;

		public PathResult(String path) {
			this.path = path;
		}
	}

	public static class HeadResult {
		public final String content;

		public HeadResult(String content) {
			this.content = content;
		}
	}

	public static class SizeResult {
		public final long bytes;

		public SizeResult(long bytes) {
			this.bytes = bytes;
		}
	}

	public static class PasteResult {
		public final String path;

		public PasteResult(String path) {
			this.path = path;
		}
	}

	public static class BackupResult {
		public final String path;

		public BackupResult(String path) {
			this.path = path;
		}
	}

	public static class ErrorResult {
		public final String error;

		public ErrorResult(String error) {
			this.error = error;
		}
	}
}
