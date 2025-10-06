from playwright.sync_api import sync_playwright, expect

def run(playwright):
    browser = playwright.chromium.launch(headless=True)
    context = browser.new_context()
    page = context.new_page()

    # Login
    page.goto("http://localhost:8080/login")
    page.get_by_label("Username").fill("user")
    page.get_by_label("Password").fill("password")
    page.get_by_role("button", name="Log in").click()
    expect(page).to_have_url("http://localhost:8080/")

    # Home page with empty state
    page.screenshot(path="jules-scratch/verification/01_home_empty.png")

    # New connection page
    # Click the "New Connection" button in the sidebar to be specific
    page.locator("#sidebar-wrapper").get_by_role("link", name="New Connection").click()
    expect(page).to_have_url("http://localhost:8080/connections/new")
    page.screenshot(path="jules-scratch/verification/02_new_connection_form.png")

    # Fill and test connection
    page.get_by_label("Connection Name").fill("Test Connection")
    page.get_by_label("Host").fill("localhost")
    page.get_by_label("Port").fill("6379")
    page.get_by_role("button", name="Test Connection").click()
    expect(page.locator("#testResult")).to_contain_text("Connection successful")
    page.screenshot(path="jules-scratch/verification/03_connection_test_success.png")

    # Save connection and view home page
    page.get_by_role("button", name="Save").click()
    expect(page).to_have_url("http://localhost:8080/")
    expect(page.get_by_text("Test Connection")).to_be_visible()
    page.screenshot(path="jules-scratch/verification/04_home_with_connection.png")

    # View dashboard
    page.locator('a[title="Dashboard"]').click()
    expect(page.locator("body")).to_contain_text("Dashboard: Test Connection")
    page.screenshot(path="jules-scratch/verification/05_dashboard.png")

    context.close()
    browser.close()

with sync_playwright() as playwright:
    run(playwright)