#!/usr/bin/env python3
"""
Demo simulation of Ctrl-Me app functionality
"""

import time
import random

class CtrlMeDemo:
    def __init__(self):
        self.sample_apps = [
            "Instagram", "TikTok", "Facebook", "Twitter", "YouTube",
            "Snapchat", "WhatsApp", "Telegram", "Reddit", "Discord"
        ]
        self.selected_apps = []
        self.time_limits = {}
        
    def show_welcome(self):
        print("🎯 Welcome to Ctrl-Me!")
        print("Your app addiction prevention assistant")
        print("=" * 40)
        
    def simulate_permission_request(self):
        print("\n📱 Requesting permissions...")
        print("   - Usage Access Permission")
        print("   - Device Admin Permission (Android)")
        print("   - Screen Time Permission (iOS)")
        time.sleep(1)
        print("✅ Permissions granted!")
        
    def show_installed_apps(self):
        print("\n📋 Installed Apps with Usage Today:")
        usage_times = [85, 120, 45, 30, 60, 15, 8, 0, 25, 40]  # Mock usage in minutes
        for i, app in enumerate(self.sample_apps, 1):
            usage = usage_times[i-1] if i-1 < len(usage_times) else 0
            usage_text = f" (Used today: {usage}m)" if usage > 0 else " (No usage today)"
            print(f"   {i}. {app}{usage_text}")
            
    def simulate_app_selection(self):
        print("\n🎯 Select apps to control (enter numbers, e.g., 1,2,5):")
        print("💡 Tip: Apps with high usage today are good candidates for control!")
        # Simulate user selecting apps 1, 2, 5 (Instagram, TikTok, YouTube - high usage apps)
        selected_indices = [0, 1, 4]  # Instagram, TikTok, YouTube
        self.selected_apps = [self.sample_apps[i] for i in selected_indices]
        
        print(f"Selected apps: {', '.join(self.selected_apps)}")
        print("✅ These apps have high usage today - good choices for control!")
        
    def simulate_time_limit_setting(self):
        print("\n⏰ Setting time limits:")
        for app in self.selected_apps:
            limit = random.choice([30, 60, 90, 120])  # minutes
            self.time_limits[app] = limit
            print(f"   {app}: {limit} minutes/day")
            
    def simulate_blocking_activation(self):
        print("\n🛡️ Activating app blocking...")
        time.sleep(1)
        print("✅ App limits are now active!")
        
        print("\n📊 Current Status:")
        for app in self.selected_apps:
            usage_today = random.randint(10, self.time_limits[app] - 10)
            remaining = self.time_limits[app] - usage_today
            print(f"   {app}: {usage_today}min used, {remaining}min remaining")
            
    def simulate_blocking_scenario(self):
        print("\n" + "="*50)
        print("🚫 BLOCKING SIMULATION")
        print("="*50)
        
        blocked_app = random.choice(self.selected_apps)
        print(f"\n📱 User tries to open {blocked_app}...")
        time.sleep(1)
        
        print(f"⛔ {blocked_app} is blocked!")
        print(f"   You've reached your daily limit.")
        print(f"   Time remaining: 0 minutes")
        print(f"   Try again tomorrow at 12:00 AM")
        
        print("\n💡 Suggested alternatives:")
        alternatives = ["Take a walk", "Read a book", "Call a friend", "Do some exercise"]
        for alt in random.sample(alternatives, 2):
            print(f"   • {alt}")
            
    def run_demo(self):
        self.show_welcome()
        self.simulate_permission_request()
        self.show_installed_apps()
        self.simulate_app_selection()
        self.simulate_time_limit_setting()
        self.simulate_blocking_activation()
        self.simulate_blocking_scenario()
        
        print("\n🎉 Demo complete!")
        print("This shows how Ctrl-Me helps prevent app addiction")
        print("by setting limits and blocking access when exceeded.")

if __name__ == "__main__":
    demo = CtrlMeDemo()
    demo.run_demo()