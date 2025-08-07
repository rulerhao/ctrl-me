@echo off
echo 🚀 Ctrl-Me GitHub Push Script
echo ================================

echo.
echo Your Git is configured as:
echo Name: Jake Tsao
echo Email: 32173057+rulerhao@users.noreply.github.com
echo.

echo 📋 Next steps:
echo 1. Create a new repository on GitHub.com named 'ctrl-me'
echo 2. Copy the repository URL (it will look like: https://github.com/YOUR_USERNAME/ctrl-me.git)
echo 3. Run the commands below:
echo.

echo 💻 Commands to run:
echo git remote add origin https://github.com/YOUR_USERNAME/ctrl-me.git
echo git branch -M main  
echo git push -u origin main
echo.

echo 🎯 Or if you have GitHub CLI installed:
echo gh repo create ctrl-me --public --source=. --remote=origin --push
echo.

echo ✅ Your local repository is ready with all files committed!
echo.
pause