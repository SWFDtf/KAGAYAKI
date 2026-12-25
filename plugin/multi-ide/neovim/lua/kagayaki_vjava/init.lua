-- KAGAYAKI vJava plugin for Neovim (0.10+)
-- Connects nvim-lspconfig / built-in vim.lsp.start to de.swfdtf.lsp.VJavaLanguageServer
-- and registers Tree-sitter filetype & queries.

local M = {}

local function find_classpath(root, custom_cp)
  if custom_cp and custom_cp ~= "" then
    return custom_cp
  end
  local classes = root .. "/build/classes/java/main"
  if vim.fn.filereadable(classes .. "/de/swfdtf/lsp/VJavaLanguageServer.class") == 1 then
    local sep = vim.fn.has("win32") == 1 and ";" or ":"
    local cp = { classes }
    local resources = root .. "/build/resources/main"
    if vim.fn.isdirectory(resources) == 1 then
      table.insert(cp, resources)
    end
    local libs = root .. "/build/install/KAGAYAKI/lib/*"
    if vim.fn.isdirectory(root .. "/build/install/KAGAYAKI/lib") == 1 then
      table.insert(cp, libs)
    end
    return table.concat(cp, sep)
  end
  return nil
end

function M.setup(opts)
  opts = opts or {}
  local java_cmd = opts.java_path or "java"

  vim.api.nvim_create_autocmd("FileType", {
    pattern = "vjava",
    callback = function(args)
      vim.bo[args.buf].commentstring = "# %s"
      vim.bo[args.buf].tabstop = 4
      vim.bo[args.buf].shiftwidth = 4
      vim.bo[args.buf].expandtab = true

      local root = vim.fs.root(args.buf, { "project.vjava.json", "build.gradle", ".git" }) or vim.fn.getcwd()
      local cp = find_classpath(root, opts.engine_classpath)
      if not cp then
        return
      end

      vim.lsp.start({
        name = "vjava_ls",
        cmd = { java_cmd, "-cp", cp, "de.swfdtf.lsp.VJavaLanguageServer", "--stdio" },
        root_dir = root,
      })
    end,
  })
end

return M
