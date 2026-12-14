import React from "react";
import { render } from "@testing-library/react";
import Login from "./Login";
import { AuthProvider } from "../../types";

describe("Login", () => {
  const originalLocation = window.location;
  let replace: jest.Mock;

  beforeEach(() => {
    replace = jest.fn();
    // jsdom's window.location can't be spied on directly, so swap it for a stub
    delete (window as any).location;
    (window as any).location = { ...originalLocation, replace };
  });

  afterEach(() => {
    (window as any).location = originalLocation;
  });

  it("should redirect to the hosted HTI login page", () => {
    render(<Login providers={[]} />);

    expect(replace).toHaveBeenCalledTimes(1);
    expect(replace).toHaveBeenCalledWith("api/session/hti_login");
  });

  it("should redirect even when other auth providers are configured", () => {
    const providers: AuthProvider[] = [
      { name: "password", Button: () => null, Panel: () => null },
      { name: "google", Button: () => null },
    ];

    const { container } = render(
      <Login providers={providers} providerName="password" />,
    );

    expect(replace).toHaveBeenCalledWith("api/session/hti_login");
    expect(container.childElementCount).toBe(0);
  });
});
